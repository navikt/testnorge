package no.nav.dolly.bestilling.instdata;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.instdata.domain.InstdataDTO;
import no.nav.dolly.bestilling.instdata.domain.InstdataKdiDTO;
import no.nav.dolly.bestilling.instdata.domain.InstdataResponse;
import no.nav.dolly.bestilling.instdata.service.InstKdiHendelseService;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.jpa.TransaksjonMapping;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.TransaksjonMappingRepository;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static java.time.LocalDateTime.now;
import static java.util.Collections.emptyList;
import static java.util.Collections.emptySet;
import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.getInfoVenter;
import static no.nav.dolly.util.EnvironmentValidationUtil.validateEnvironments;
import static org.apache.commons.lang3.BooleanUtils.isTrue;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class InstdataClient implements ValidationClientRegister {

    private static final String IDENT = "ident";
    private static final String INST2 = "INST2";
    private static final String INST2_STATUS = "INST2_STATUS#%s";
    private static final String KDI_STATUS = "KDI_STATUS#%s";
    private static final String INSTDATA = "Institusjonsopphold";

    private final ErrorStatusDecoder errorStatusDecoder;
    private final InstKdiHendelseService instKdiHendelseService;
    private final InstdataConsumer instdataConsumer;
    private final JsonMapper jsonMapper;
    private final MapperFacade mapperFacade;
    private final TransactionHelperService transactionHelperService;
    private final TransaksjonMappingRepository transaksjonMappingRepository;
    private final BestillingRepository bestillingRepository;

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("instdata", "instdataKdi");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {

        return instdataConsumer.getMiljoer()
                .map(miljoer ->
                        validateEnvironments(bestilling,
                                !bestilling.getInstdata().isEmpty(),
                                miljoer.getInstitusjonsoppholdEnvironments(),
                                "institusjonsopphold") +
                        validateEnvironments(bestilling,
                                nonNull(bestilling.getInstdataKdi()),
                                miljoer.getKdiEnvironments(),
                                "fengselsopphold"));
    }

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        if ((bestilling.getInstdata().isEmpty() && isNull(bestilling.getInstdataKdi())) || bestilling.getEnvironments().isEmpty()) {

            return Mono.empty();
        }

        return oppdaterStatus(progress, prepInitStatus(bestilling))
                .then(Flux.merge(doInst2Bestilling(bestilling, dollyPerson, dollyPerson.isOpprettEndre())
                                        .map(INST2_STATUS::formatted),
                                doInstKdiBestilling(bestilling, dollyPerson, progress.getBestillingId(), dollyPerson.isOpprettEndre())
                                        .map(KDI_STATUS::formatted))
                        .collect(Collectors.joining("|"))
                        .filter(resultat -> !resultat.isBlank())
                        .flatMap(resultat -> oppdaterStatus(progress, resultat)));
    }

    private Mono<String> doInstKdiBestilling(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson,
                                             Long bestillingId, boolean isOpprettEndre) {

        return Mono.just(bestilling)
                .filter(_ -> nonNull(bestilling.getInstdataKdi()) &&
                             !bestilling.getEnvironments().isEmpty())
                .flatMap(_ -> instKdiHendelseService.getOppdaterBestilling(bestilling,
                        bestillingId, isOpprettEndre))
                .flatMap(instKdiData -> instdataConsumer.getMiljoer()
                        .flatMapMany(miljoer -> Flux.fromIterable(miljoer.getKdiEnvironments())
                                .filter(miljoe -> bestilling.getEnvironments().contains(miljoe))
                                .map(miljoe -> {
                                    var context = MappingContextUtils.getMappingContext();
                                    context.setProperty(IDENT, dollyPerson.getIdent());
                                    context.setProperty("miljoe", miljoe);
                                    return mapperFacade.map(instKdiData, InstdataKdiDTO.class, context);
                                }))
                        .flatMap(instKdiRequest -> postInstdataKdi(instKdiRequest, dollyPerson.getIdent()))
                        .collect(Collectors.joining(",")))
                .filter(resultat -> !resultat.isBlank());
    }

    private Flux<String> doInst2Bestilling(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, boolean isOpprettEndre) {

        return Mono.just(bestilling)
                .filter(_ -> !bestilling.getInstdata().isEmpty() && !bestilling.getEnvironments().isEmpty())
                .flatMapMany(_ -> {
                    var context = MappingContextUtils.getMappingContext();
                    context.setProperty(IDENT, dollyPerson.getIdent());
                    return Mono.just(mapperFacade.mapAsList(bestilling.getInstdata(), InstdataDTO.class, context));
                })
                .flatMap(instdata -> instdataConsumer.getMiljoer()
                        .flatMapMany(miljoer -> Flux.fromIterable(miljoer.getInstitusjonsoppholdEnvironments())
                                .filter(miljoe -> bestilling.getEnvironments().contains(miljoe))
                                .flatMap(miljoe -> postInstdata(isOpprettEndre, instdata, miljoe, bestilling.getId()))
                                .collect(Collectors.joining(","))));
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress,
                BestillingProgress::getInstdataStatus,
                BestillingProgress::setInstdataStatus, status);
    }

    @Override
    public void release(List<String> identer) {

        instdataConsumer.deleteInstdata(identer)
                .subscribe(
                        _ -> log.info("Slettet identer fra Inst2"),
                        throwable -> log.error("Feil ved sletting av identer fra Inst2", throwable));
        instdataConsumer.deleteInstKdiData(identer)
                .subscribe(
                        _ -> log.info("Slettet identer fra Institusjonsopphold fengsel (KDI)"),
                        throwable -> log.error("Feil ved sletting av identer fra Institusjonsopphold fengsel (KDI)", throwable));
    }

    private Mono<List<InstdataDTO>> filterInstdata(List<InstdataDTO> instdataRequest, String miljoe, Long bestillingId) {

        if (instdataRequest.isEmpty()) {
            return Mono.just(emptyList());
        }

        return (Mono.zip(getOpprettedeOppholdIder(bestillingId, instdataRequest.getFirst().getNorskident(), miljoe),
                        instdataConsumer.getInstdata(instdataRequest.getFirst().getNorskident(), miljoe))
                .flatMap(tuple -> {
                    var opprettedeOppholdIder = tuple.getT1();
                    var eksisterende = tuple.getT2();
                    log.info("Instdata hentet data fra {}: {}", miljoe, eksisterende.getInstitusjonsopphold());
                    return Flux.fromIterable(instdataRequest)
                            .filter(request -> eksisterende.getInstitusjonsopphold()
                                    .getOrDefault(miljoe, emptyList())
                                    .stream()
                                    .noneMatch(fraMiljoe -> fraMiljoe.equals(request) ||
                                                            opprettedeOppholdIder.contains(fraMiljoe.getOppholdId())))
                            .collectList()
                            .flatMap(newInstdata -> newInstdata.isEmpty() ?
                                    Flux.fromIterable(eksisterende.getInstitusjonsopphold()
                                                    .getOrDefault(miljoe, emptyList()))
                                            .map(instdata -> InstdataDTO.builder()
                                                    .oppholdId(instdata.getOppholdId())
                                                    .eksisterende(true)
                                                    .build())
                                            .collectList() :
                                    Mono.just(newInstdata));
                }));
    }

    private Mono<Void> registrerTidligereBestillinger(String ident, String miljoe, Long bestillingId) {

        return bestillingRepository.findBestillingerByIdent(ident)
                .filter(bestilling -> isNull(bestilling.getOpprettetFraId()) &&
                                      isNull(bestilling.getGjenopprettetFraIdent()) &&
                                      isNull(bestilling.getOpprettetFraGruppeId()) &&
                                      !bestillingId.equals(bestilling.getId()))
                .flatMap(bestilling -> {
                    var bestKriterier = jsonMapper.readValue(bestilling.getBestKriterier(), RsDollyUtvidetBestilling.class);
                    if (bestKriterier.getInstdata().isEmpty()) {
                        return Mono.empty();
                    }
                    return transaksjonMappingRepository.findAllBySystemAndIdent(INST2, ident)
                            .filter(mapping -> mapping.getMiljoe().equals(miljoe) &&
                                               !mapping.getBestillingId().equals(bestillingId))
                            .hasElements()
                            .flatMap(exists -> {
                                if (isTrue(exists)) {
                                    return Mono.empty();
                                }
                                var context = MappingContextUtils.getMappingContext();
                                context.setProperty(IDENT, ident);
                                var request = mapperFacade.mapAsList(bestKriterier.getInstdata(), InstdataDTO.class, context);
                                return instdataConsumer.getInstdata(ident, miljoe)
                                        .flatMapMany(response ->
                                                Flux.fromIterable(request)
                                                        .flatMap(opphold -> Flux.fromIterable(response.getInstitusjonsopphold()
                                                                        .getOrDefault(miljoe, emptyList()))
                                                                .filter(fraMiljoe -> fraMiljoe.equals(opphold)))
                                                        .map(InstdataDTO::getOppholdId)
                                                        .collect(Collectors.toSet()))
                                        .flatMap(oppholdIder -> saveTransaksjonId(oppholdIder, ident, miljoe, bestillingId))
                                        .then();
                            });
                })
                .then();
    }

    private Mono<Set<String>> getOpprettedeOppholdIder(Long bestillingId, String ident, String miljoe) {

        return transaksjonMappingRepository.findAllByBestillingId(bestillingId)
                .filter(mapping -> mapping.getSystem().equals(INST2) &&
                                   mapping.getIdent().equals(ident) &&
                                   mapping.getMiljoe().equals(miljoe))
                .next()
                .flatMap(mapping -> {
                    try {
                        return Mono.just(jsonMapper.readValue(mapping.getTransaksjonId(), new TypeReference<Set<String>>() {
                        }));
                    } catch (JacksonException e) {
                        log.error("Transaksjonsmapping for bestillingId {} har ikke gyldig JSON: {}", bestillingId,
                                mapping.getTransaksjonId(), e);
                        return Mono.just(new HashSet<String>());
                    }
                })
                .switchIfEmpty(Mono.just(emptySet()));
    }

    private String prepInitStatus(RsDollyUtvidetBestilling bestilling) {

        var miljoerString = bestilling.getEnvironments().stream()
                .map(miljo -> String.format("%s:%s", miljo, getInfoVenter(INSTDATA)))
                .collect(Collectors.joining(","));
        return Stream.of(bestilling.getInstdata().isEmpty() ? null : INST2_STATUS.formatted(miljoerString),
                        bestilling.getInstdataKdi() == null ? null : KDI_STATUS.formatted(miljoerString))
                .filter(Objects::nonNull)
                .collect(Collectors.joining("|"));
    }

    private String getStatus(InstdataResponse response) {

        return response.getStatus().is2xxSuccessful() ? "OK" :
                errorStatusDecoder.getErrorText(response.getStatus(),
                        response.getFeilmelding());
    }

    private String getOppholdId(InstdataResponse response) {

        return response.getInstitusjonsopphold().values().stream()
                .flatMap(Collection::stream)
                .map(InstdataDTO::getOppholdId)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse("1");
    }

    private Mono<String> postInstdata(boolean isOpprettEndre, List<InstdataDTO> instdata, String miljoe, Long bestillingId) {

        var lagredeOppholdIder = new AtomicReference<Set<String>>(new HashSet<>());

        return Mono.defer(() -> {
                    if (instdata.stream().anyMatch(request -> isNotBlank(request.getOppholdId()))) {
                        return registrerTidligereBestillinger(instdata.getFirst().getNorskident(), miljoe, bestillingId);
                    } else {
                        return Mono.empty();
                    }
                })
                .then(isOpprettEndre ? Mono.just(instdata) : filterInstdata(instdata, miljoe, bestillingId))
                .flatMap(newInstdata -> {
                    if (!newInstdata.isEmpty() && !newInstdata.getFirst().isEksisterende()) {
                        return instdataConsumer.postInstdata(newInstdata, miljoe)
                                .flatMap(response -> {
                                    if (response.getStatus().is2xxSuccessful()) {
                                        lagredeOppholdIder.get().addAll(
                                                response.getInstitusjonsopphold()
                                                        .getOrDefault(miljoe, emptyList()).stream()
                                                        .map(InstdataDTO::getOppholdId)
                                                        .collect(Collectors.toSet()));
                                    }
                                    return Mono.just(response);
                                })
                                .map(response -> String.format("%s:oppholdId=%s$%s",
                                        miljoe, getOppholdId(response), getStatus(response)))
                                .collect(Collectors.joining(","))
                                .flatMap(status -> saveTransaksjonId(lagredeOppholdIder.get(),
                                        instdata.getFirst().getNorskident(), miljoe, bestillingId)
                                        .zipWith(Mono.just(status)))
                                .map(Tuple2::getT2);
                    } else {
                        return (newInstdata.isEmpty() ? Mono.just(new TransaksjonMapping()) :
                                saveTransaksjonId(newInstdata.stream()
                                                .map(InstdataDTO::getOppholdId)
                                                .collect(Collectors.toSet()),
                                        instdata.getFirst().getNorskident(), miljoe, bestillingId))
                                .map(_ -> "%s:oppholdId=1$OK".formatted(miljoe));
                    }
                });
    }

    private Mono<TransaksjonMapping> saveTransaksjonId(Set<String> oppholdIder, String ident, String miljoe, Long bestillingId) {

        return oppholdIder.isEmpty() ?
                Mono.just(new TransaksjonMapping()) :
                transaksjonMappingRepository.findAllByBestillingId(bestillingId)
                        .filter(mapping ->
                                mapping.getSystem().equals(INST2) &&
                                mapping.getIdent().equals(ident) &&
                                mapping.getMiljoe().equals(miljoe))
                        .next()
                        .map(existingMapping -> {
                            existingMapping.setTransaksjonId(jsonMapper.writeValueAsString(oppholdIder));
                            existingMapping.setDatoEndret(now());
                            return existingMapping;
                        })
                        .flatMap(transaksjonMappingRepository::save)
                        .switchIfEmpty(Mono.defer(() -> transaksjonMappingRepository.save(TransaksjonMapping.builder()
                                .bestillingId(bestillingId)
                                .system(INST2)
                                .ident(ident)
                                .miljoe(miljoe)
                                .transaksjonId(jsonMapper.writeValueAsString(oppholdIder))
                                .datoEndret(now())
                                .build())));
    }

    private Mono<String> postInstdataKdi(InstdataKdiDTO instdata, String ident) {

        return instdataConsumer.postInstdataKdi(instdata, ident)
                .map(response -> "%s:%s".formatted(
                        instdata.getEnvironment(),
                        response.getStatus().is2xxSuccessful() ? "OK" :
                                ErrorStatusDecoder.encodeStatus(errorStatusDecoder.getErrorText(response.getStatus(),
                                        response.getFeilmelding()))));
    }
}
