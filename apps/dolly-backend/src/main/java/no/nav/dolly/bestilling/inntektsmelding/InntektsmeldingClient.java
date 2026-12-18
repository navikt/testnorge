package no.nav.dolly.bestilling.inntektsmelding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.inntektsmelding.domain.InntektsmeldingResponse;
import no.nav.dolly.bestilling.inntektsmelding.domain.TransaksjonMappingDTO;
import no.nav.dolly.bestilling.inntektsmelding.dto.TransaksjonmappingIdDTO;
import no.nav.dolly.config.ApplicationConfig;
import no.nav.dolly.consumer.dokumentarkiv.SafConsumer;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.jpa.TransaksjonMapping;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.dolly.service.TransaksjonMappingService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.RsInntektsmelding;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper;
import no.nav.testnav.libs.dto.inntektsmeldingservice.v1.requests.InntektsmeldingRequest;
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
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Collections.singletonList;
import static java.util.Objects.nonNull;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.encodeStatus;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.getInfoVenter;
import static no.nav.dolly.util.EnvironmentValidationUtil.validateEnvironments;
import static no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper.INNTKMELD;
import static org.apache.commons.lang3.BooleanUtils.isFalse;
import static org.apache.commons.lang3.BooleanUtils.isTrue;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class InntektsmeldingClient implements ValidationClientRegister {

    private static final String STATUS_FMT = "%s:%s";
    private static final Set<String> TILGJENGELIGE_MILJOER = Set.of("q1", "q2", "q4");

    private final ApplicationConfig applicationConfig;
    private final ErrorStatusDecoder errorStatusDecoder;
    private final InntektsmeldingConsumer inntektsmeldingConsumer;
    private final MapperFacade mapperFacade;
    private final JsonMapper jsonMapper;
    private final SafConsumer safConsumer;
    private final TransactionHelperService transactionHelperService;
    private final TransaksjonMappingService transaksjonMappingService;

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("inntektsmelding");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {
        return Mono.just(validateEnvironments(bestilling, bestilling.isExistInntekstsmelding(), TILGJENGELIGE_MILJOER, "inntektsmeldinger"));
    }

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        return Mono.just(bestilling)
                .filter(RsDollyBestilling::isExistInntekstsmelding)
                .flatMap(bestilling1 -> oppdaterStatus(progress, bestilling.getEnvironments().stream()
                        .map(miljoe -> STATUS_FMT.formatted(miljoe, getInfoVenter(SystemTyper.INNTKMELD.getBeskrivelse())))
                        .collect(Collectors.joining(",")))
                        .thenReturn(bestilling1))
                .map(RsDollyBestilling::getInntektsmelding)
                .flatMap(_ -> Flux.fromIterable(bestilling.getEnvironments())
                        .flatMap(miljoe -> isOpprettDokument(miljoe, dollyPerson.getIdent(), bestilling.getId(), dollyPerson.isOpprettEndre())
                                .flatMapMany(isOpprett -> isTrue(isOpprett) ?
                                        postInntektsmelding(bestilling.getInntektsmelding(), dollyPerson.getIdent(), miljoe, bestilling.getId()) :
                                        Mono.just(miljoe + ":OK")))
                        .doOnNext(status ->
                                log.info("Inntektsmelding status for {} ", status))
                        .timeout(Duration.ofSeconds(applicationConfig.getClientTimeout()))
                        .onErrorResume(error -> {
                            log.error("Feil i inntektsmelding-flyten for {}: {}",
                                    dollyPerson.getIdent(), error.getMessage(), error);
                            return getErrors(error, bestilling.getEnvironments());
                        })
                        .collect(Collectors.joining(","))
                        .flatMap(status -> oppdaterStatus(progress, status)));
    }

    @Override
    public void release(List<String> identer) {

        // Inntektsmelding mangler pt. sletting
    }

    private Mono<Boolean> isOpprettDokument(String miljoe, String ident, Long bestillingId, Boolean isOpprettEndre) {

        if (isTrue(isOpprettEndre)) {
            return Mono.just(true);
        }

        return transaksjonMappingService.getTransaksjonMapping(INNTKMELD.name(), ident, bestillingId)
                .doOnNext(transaksjonMapping -> log.info("Eksisterende transaksjonmapping {}", transaksjonMapping))
                .filter(transaksjonMapping -> miljoe.equals(transaksjonMapping.getMiljoe()))
                .map(transaksjon -> fromJson(transaksjon.getTransaksjonId()))
                .doOnNext(transaksjon -> log.info("Verdi fra transaksjonmapping {}", transaksjon))
                .flatMap(transaksjon -> nonNull(transaksjon.getDokument()) ?
                        safConsumer.getDokument(miljoe, transaksjon.getDokument().getJournalpostId(),
                                        transaksjon.getDokument().getDokumentInfoId(), "ORIGINAL")
                                .map(status -> isBlank(status.getFeilmelding()) && isNotBlank(status.getDokument())) :
                        Mono.just(false))
                .doOnNext(status -> log.info("Dokument eksisterer {}", status))
                .reduce(true, (a, b) -> a && b)
                .flatMap(finnes -> {
                    if (isFalse(finnes)) {
                        return transaksjonMappingService.delete(ident, miljoe, INNTKMELD.name(), bestillingId)
                                .thenReturn(finnes);
                    }
                    return Mono.just(false);
                })
                .map(BooleanUtils::isFalse)
                .doOnNext(ok -> log.info("Opprett dokument {}", ok))
                .defaultIfEmpty(true);
    }

    private Flux<String> getErrors(Throwable error, Set<String> environments) {

        return Flux.fromIterable(environments)
                .map(env -> STATUS_FMT.formatted(env,
                        encodeStatus(WebClientError.describe(error).getMessage())));
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress,
                BestillingProgress::getInntektsmeldingStatus,
                BestillingProgress::setInntektsmeldingStatus, status);
    }

    private Mono<String> postInntektsmelding(

            RsInntektsmelding inntektsmelding,
            String ident,
            String miljoe,
            Long bestillingid) {

        var context = MappingContextUtils.getMappingContext();
        context.setProperty("ident", ident);
        context.setProperty("miljoe", miljoe);
        var inntektsmeldingRequest = mapperFacade.map(inntektsmelding, InntektsmeldingRequest.class, context);
        log.info("Sender inntektsmelding for {} i {} med {} inntekt(er)",
                ident, miljoe, inntektsmeldingRequest.getInntekter().size());

        return inntektsmeldingConsumer
                .postInntektsmelding(inntektsmeldingRequest)
                .doOnNext(response -> log.info("Mottatt inntektsmelding-respons for {} i {} - dokumenter: {}, error: {}",
                        ident, miljoe, response.getDokumenter().size(), response.getError()))
                .flatMap(response -> {
                    if (isBlank(response.getError())) {
                        var mappings = getMapping(response, ident, bestillingid, miljoe, inntektsmeldingRequest);
                        log.info("Lagrer {} TransaksjonMapping(er) for {} i {}", mappings.size(), ident, miljoe);
                        return transaksjonMappingService.saveAll(mappings)
                                .thenReturn(miljoe + ":OK");
                    } else {
                        log.error("Feilet å legge inn person: {} til Inntektsmelding miljø: {} feilmelding {}",
                                inntektsmeldingRequest.getArbeidstakerFnr(), miljoe, response.getError());

                        return Mono.just(String.format(STATUS_FMT, miljoe,
                                errorStatusDecoder.getErrorText(response.getStatus(), response.getError())));
                    }
                });
    }

    private List<TransaksjonMapping> getMapping(InntektsmeldingResponse response, String ident, Long bestillingid,
                                                String miljoe, InntektsmeldingRequest inntektsmeldingRequest) {

        return response
                .getDokumenter()
                .stream()
                .map(dokument ->
                        TransaksjonMapping
                                .builder()
                                .ident(ident)
                                .bestillingId(bestillingid)
                                .transaksjonId(toJson(TransaksjonMappingDTO.builder()
                                        .request(InntektsmeldingRequest.builder()
                                                .arbeidstakerFnr(ident)
                                                .inntekter(singletonList(inntektsmeldingRequest.getInntekter()
                                                        .get(response.getDokumenter().indexOf(dokument))))
                                                .joarkMetadata(inntektsmeldingRequest.getJoarkMetadata())
                                                .miljoe(miljoe)
                                                .build())
                                        .dokument(dokument)
                                        .build()))
                                .datoEndret(LocalDateTime.now())
                                .miljoe(miljoe)
                                .system(INNTKMELD.name())
                                .build()
                )
                .toList();
    }

    private String toJson(Object object) {

        try {
            return jsonMapper.writeValueAsString(object);
        } catch (JacksonException e) {
            log.error("Feilet å konvertere dokument fra inntektsmelding", e);
        }
        return null;
    }

    private TransaksjonmappingIdDTO fromJson(JsonNode transaksjon) {

        try {
            if (nonNull(transaksjon)) {
                var transaksjonMapping = jsonMapper.treeToValue(transaksjon, TransaksjonmappingIdDTO.class);
                if (isNotBlank(transaksjonMapping.getDokumentInfoId())) {
                    transaksjonMapping.setDokument(TransaksjonmappingIdDTO.Dokument.builder()
                            .dokumentInfoId(transaksjonMapping.getDokumentInfoId())
                            .journalpostId(transaksjonMapping.getJournalpostId())
                            .build());
                }
                return transaksjonMapping;
            } else {
                return new TransaksjonmappingIdDTO();
            }
        } catch (JacksonException e) {
            log.error("Feilet å konvertere transaksjonsId for inntektsmelding", e);
            return new TransaksjonmappingIdDTO();
        }
    }
}
