package no.nav.dolly.bestilling.dokarkiv;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.dokarkiv.domain.DokarkivRequest;
import no.nav.dolly.bestilling.dokarkiv.domain.DokarkivResponse;
import no.nav.dolly.bestilling.dokarkiv.domain.JoarkTransaksjon;
import no.nav.dolly.bestilling.dokarkiv.dto.TransaksjonIdDTO;
import no.nav.dolly.bestilling.personservice.PersonServiceConsumer;
import no.nav.dolly.consumer.dokumentarkiv.SafConsumer;
import no.nav.dolly.domain.PdlPersonBolk;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.jpa.TransaksjonMapping;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.service.DokumentService;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.dolly.service.TransaksjonMappingService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.dokarkiv.RsDokarkiv;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import org.apache.commons.lang3.BooleanUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.encodeStatus;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.getInfoVenter;
import static no.nav.dolly.util.EnvironmentValidationUtil.validateEnvironments;
import static no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper.DOKARKIV;
import static org.apache.commons.lang3.BooleanUtils.isFalse;
import static org.apache.commons.lang3.BooleanUtils.isTrue;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.commons.lang3.exception.ExceptionUtils.getThrowableList;

@Slf4j
@Service
@RequiredArgsConstructor
public class DokarkivClient implements ValidationClientRegister {

    private static final int CHUNK_SIZE = 500_000;
    private static final Duration OPERATION_TIMEOUT = Duration.ofMinutes(2);
    private static final Set<String> DOKARKIV_MILJOER = Set.of("q1", "q2", "q4");

    private final DokarkivConsumer dokarkivConsumer;
    private final DokumentService dokumentService;
    private final ErrorStatusDecoder errorStatusDecoder;
    private final MapperFacade mapperFacade;
    private final JsonMapper jsonMapper;
    private final PersonServiceConsumer personServiceConsumer;
    private final SafConsumer safConsumer;
    private final TransactionHelperService transactionHelperService;
    private final TransaksjonMappingService transaksjonMappingService;

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("dokarkiv");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {

        return Mono.just(validateEnvironments(bestilling, !bestilling.getDokarkiv().isEmpty(),
                DOKARKIV_MILJOER, "dokumenter i Dokarkiv"));
    }

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        if (bestilling.getDokarkiv().isEmpty()) {
            return Mono.empty();
        }

        return oppdaterStatus(progress, bestilling.getEnvironments().stream()
                .map(miljo -> "%s:%s".formatted(miljo, getInfoVenter(DOKARKIV.name())))
                .collect(Collectors.joining(",")))
                .then(getPersonData(dollyPerson.getIdent())
                        .flatMap(person -> getFilteredMiljoer(bestilling.getEnvironments())
                                .flatMapMany(miljoer -> Flux.fromIterable(miljoer)
                                        .flatMap(miljoe -> isOpprettDokument(miljoe, dollyPerson.getIdent(), bestilling.getId(), dollyPerson.isOpprettEndre())
                                                .flatMap(isOpprettDokument -> isTrue(isOpprettDokument)
                                                        ?
                                                        Flux.fromIterable(bestilling.getDokarkiv())
                                                                .flatMap(dokarkiv ->
                                                                        buildRequest(dokarkiv, person, bestilling.getId())
                                                                                .flatMap(this::uploadLargeDocumentsToProxy)
                                                                                .flatMap(request -> dokarkivConsumer.postDokarkiv(miljoe, request)))
                                                                .collectList()
                                                                .flatMap(status -> getStatus(dollyPerson.getIdent(), bestilling.getId(), status))
                                                        :
                                                        Mono.just(miljoe + ":OK")
                                                )
                                        )
                                        .timeout(OPERATION_TIMEOUT)
                                        .onErrorResume(error -> getErrors(error, miljoer))
                                ))
                        .collect(Collectors.joining(","))
                        .flatMap(status -> oppdaterStatus(progress, status)));
    }

    @Override
    public void release(List<String> identer) {

        // Sletting er ikke støttet
    }

    private Mono<Boolean> isOpprettDokument(String miljoe, String ident, Long bestillingId, Boolean isOpprettEndre) {

        if (isTrue(isOpprettEndre)) {
            return Mono.just(true);
        }

        return transaksjonMappingService.getTransaksjonMapping(DOKARKIV.name(), ident, bestillingId)
                .filter(transaksjonMapping -> transaksjonMapping.getMiljoe().equals(miljoe))
                .mapNotNull(transaksjon -> fromJson(transaksjon.getTransaksjonId()))
                .flatMap(transaksjoner -> Flux.fromIterable(transaksjoner)
                        .flatMap(transaksjon -> safConsumer.getDokument(miljoe, transaksjon.getJournalpostId(),
                                transaksjon.getDokumentInfoId(), "ARKIV")))
                .map(status -> isBlank(status.getFeilmelding()) && isNotBlank(status.getDokument()))
                .reduce(true, (a, b) -> a && b)
                .flatMap(status -> {
                    if (isFalse(status)) {
                        return transaksjonMappingService.delete(ident, miljoe, DOKARKIV.name(), bestillingId)
                                .thenReturn(status);
                    }
                    return Mono.just(status);
                })
                .map(BooleanUtils::isFalse)
                .defaultIfEmpty(true);
    }

    private Flux<String> getErrors(Throwable error, List<String> miljoer) {

        log.error("Dokarkiv-operasjonen feilet for miljøer {}: feiltype={}, årsakstyper={}, konfigurertTidsgrense={}",
                miljoer, error.getClass().getSimpleName(),
                getThrowableList(error).stream().map(cause -> cause.getClass().getSimpleName()).toList(),
                OPERATION_TIMEOUT);

        return Flux.fromIterable(miljoer)
                .map(miljoe -> "%s:%s".formatted(miljoe, encodeStatus(WebClientError.describe(error).getMessage())));
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress,
                BestillingProgress::getDokarkivStatus,
                BestillingProgress::setDokarkivStatus, status);
    }

    private Mono<List<String>> getFilteredMiljoer(Set<String> miljoer) {

        return dokarkivConsumer.getEnvironments()
                .flatMapMany(Flux::fromIterable)
                .filter(miljoer::contains)
                .collectList();
    }

    private Mono<String> getStatus(String ident, Long bestillingId, List<DokarkivResponse> response) {

        if (isNull(response)) {
            return Mono.just("UKJENT:Intet svar");
        }

        if (response.stream().allMatch(arkiv -> isBlank(arkiv.getFeilmelding()))) {

            return saveTransaksjonId(response, ident, bestillingId, response.getFirst().getMiljoe())
                    .then(Mono.just(response.getFirst().getMiljoe() + ":OK"));

        } else {

            return Mono.just("%s:FEIL=Teknisk feil se logg! %s".formatted(response.getFirst().getMiljoe(),
                    response.stream()
                            .filter(arkiv -> isNotBlank(arkiv.getFeilmelding()))
                            .map(arkiv -> encodeStatus(errorStatusDecoder.getStatusMessage(arkiv.getFeilmelding())))
                            .findFirst()
                            .orElse("UKJENT")));
        }
    }

    private Flux<PdlPersonBolk.PersonBolk> getPersonData(String ident) {

        return personServiceConsumer.getPdlPersoner(List.of(ident))
                .filter(pdlPersonBolk -> nonNull(pdlPersonBolk.getData()))
                .map(PdlPersonBolk::getData)
                .map(PdlPersonBolk.Data::getHentPersonBolk)
                .flatMap(Flux::fromIterable)
                .filter(personBolk -> nonNull(personBolk.getPerson()));
    }

    private Mono<DokarkivRequest> buildRequest(RsDokarkiv rsDokarkiv, PdlPersonBolk.PersonBolk personBolk, Long bestillingId) {

        return dokumentService.getDokumenterByBestilling(bestillingId)
                .collectList()
                .map(dokumenter -> {
                    var context = new MappingContext.Factory().getContext();
                    context.setProperty("personBolk", personBolk);
                    context.setProperty("dokumenter", dokumenter);
                    return context;
                })
                .map(context -> mapperFacade.map(rsDokarkiv, DokarkivRequest.class, context));
    }

    private Mono<TransaksjonMapping> saveTransaksjonId(List<DokarkivResponse> response, String ident, Long bestillingId, String miljoe) {

        return transaksjonMappingService.save(
                TransaksjonMapping.builder()
                        .ident(ident)
                        .bestillingId(bestillingId)
                        .transaksjonId(toJson(response.stream()
                                .map(arkiv -> JoarkTransaksjon.builder()
                                        .journalpostId(arkiv.getJournalpostId())
                                        .dokumentInfoId(arkiv.getDokumenter().getFirst().getDokumentInfoId())
                                        .build())
                                .toList()))
                        .datoEndret(LocalDateTime.now())
                        .miljoe(miljoe)
                        .system(DOKARKIV.name())
                        .build());
    }

    private String toJson(Object object) {

        try {
            return jsonMapper.writeValueAsString(object);
        } catch (JacksonException e) {
            log.error("Feilet å konvertere transaksjonsId for dokarkiv", e);
        }
        return null;
    }

    private List<TransaksjonIdDTO> fromJson(JsonNode transaksjon) {

        var transaksjoner = new ArrayList<TransaksjonIdDTO>();
        transaksjon.iterator()
                .forEachRemaining(node ->
                        {
                            try {
                                transaksjoner.add(jsonMapper.treeToValue(node, TransaksjonIdDTO.class));
                            } catch (JacksonException e) {
                                log.error("Feilet å konvertere transaksjonsId for dokarkiv", e);
                            }
                        }
                );
        return transaksjoner;
    }

    private Mono<DokarkivRequest> uploadLargeDocumentsToProxy(DokarkivRequest request) {

        var largeVariants = request.getDokumenter().stream()
                .flatMap(dok -> dok.getDokumentvarianter().stream())
                .filter(variant -> isNotBlank(variant.getFysiskDokument()) && variant.getFysiskDokument().length() > CHUNK_SIZE)
                .toList();

        if (largeVariants.isEmpty()) {
            return Mono.just(request);
        }

        return Flux.fromIterable(largeVariants)
                .flatMap(variant -> uploadSingleDocumentToProxy(variant.getFysiskDokument())
                        .doOnNext(uploadId -> {
                            variant.setUploadReferanse(uploadId);
                            variant.setFysiskDokument(null);
                        }))
                .then(Mono.just(request));
    }

    private Mono<String> uploadSingleDocumentToProxy(String content) {

        return dokarkivConsumer.initProxyUpload()
                .flatMap(uploadId -> {
                    var chunkCount = Math.ceilDiv(content.length(), CHUNK_SIZE);
                    return Flux.range(0, chunkCount)
                            .concatMap(chunkIndex -> {
                                var start = chunkIndex * CHUNK_SIZE;
                                var end = start + Math.min(CHUNK_SIZE, content.length() - start);
                                return dokarkivConsumer.appendProxyChunk(uploadId, content.substring(start, end));
                            })
                            .then(Mono.just(uploadId));
                });
    }
}