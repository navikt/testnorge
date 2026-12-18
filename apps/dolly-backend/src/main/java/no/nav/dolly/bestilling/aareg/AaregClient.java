package no.nav.dolly.bestilling.aareg;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.aareg.domain.ArbeidsforholdRespons;
import no.nav.dolly.bestilling.organisasjonforvalter.OrganisasjonConsumer;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.OrganisasjonFraMiljoeDTO;
import no.nav.dolly.config.ApplicationConfig;
import no.nav.dolly.consumer.kodeverk.KodeverkConsumer;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.testnav.libs.dto.aareg.v1.Arbeidsforhold;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAareg;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsOrganisasjon;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static no.nav.dolly.bestilling.aareg.util.AaregUtility.appendArbeidsforholdId;
import static no.nav.dolly.bestilling.aareg.util.AaregUtility.getMaxArbeidsforholdId;
import static no.nav.dolly.bestilling.aareg.util.AaregUtility.isEqualArbeidsforhold;
import static no.nav.dolly.bestilling.aareg.util.AaregUtility.isNyttArbeidsforhold;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.getInfoVenter;
import static no.nav.dolly.util.EnvironmentValidationUtil.validateEnvironments;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class AaregClient implements ValidationClientRegister {

    public static final Set<String> MILJOER_SUPPORTED = Set.of("q1", "q2", "q4");
    public static final String IDENT = "Ident";
    private static final String SYSTEM = "AAREG";
    private static final Set<String> GYLDIGE_ENHETSTYPER = Set.of("BEDR", "AAFY");

    private final AaregConsumer aaregConsumer;
    private final ApplicationConfig applicationConfig;
    private final ErrorStatusDecoder errorStatusDecoder;
    private final KodeverkConsumer kodeverkConsumer;
    private final MapperFacade mapperFacade;
    private final OrganisasjonConsumer organisasjonConsumer;
    private final TransactionHelperService transactionHelperService;

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        if (bestilling.getAareg().isEmpty() ||
            bestilling.getAareg().stream().noneMatch(aareg -> nonNull(aareg.getArbeidsgiver()))) {

            return Mono.empty();
        }

        var miljoer = bestilling.getEnvironments().stream()
                .filter(MILJOER_SUPPORTED::contains)
                .collect(Collectors.toSet());

        return oppdaterStatus(progress, miljoer.stream()
                .map(miljo -> "%s:%s".formatted(miljo, getInfoVenter(SYSTEM)))
                .collect(Collectors.joining(",")))
                .then(sendArbeidsforhold(bestilling, dollyPerson, miljoer)
                        .timeout(Duration.ofSeconds(applicationConfig.getClientTimeout()))
                        .onErrorResume(error -> getErrors(error, miljoer))
                        .flatMap(status -> oppdaterStatus(progress, status)));
    }

    private Mono<String> getErrors(Throwable error, Set<String> miljoer) {

        var decoded = WebClientError.describe(error);
        return Mono.just(miljoer.stream()
                .map(miljoe -> "%s:Feil= %s".formatted(miljoe, ErrorStatusDecoder.encodeStatus(
                        (isBlank(decoded.getMessage()) ? decoded.getStatus().toString() : decoded.getMessage()))))
                .collect(Collectors.joining(",")));
    }

    @Override
    public void release(List<String> identer) {

        // Sletting av arbeidsforhold er pt ikke støttet
    }

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("aareg");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {

        if (bestilling.getAareg().isEmpty()) {
            return Mono.empty();
        }

        var miljoeErrStatus = validateEnvironments(bestilling, true, MILJOER_SUPPORTED, "arbeidsforhold i Aareg");

        if (!miljoeErrStatus.isEmpty()) {
            return Mono.just(miljoeErrStatus);
        }

        var organisasjoner = bestilling.getAareg().stream()
                .map(aareg -> aareg.getArbeidsgiver() instanceof RsOrganisasjon org ? org.getOrgnummer() : null)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();

        var kodeverk = Set.of("Arbeidsforholdstyper", "Yrker", "Fartsområder", "Skipsregistre", "Skipstyper");

        return Mono.zip(
                        Flux.fromIterable(organisasjoner)
                                .flatMap(orgnummer -> organisasjonConsumer.hentOrganisasjonFraMiljoe(orgnummer)
                                        .map(perMiljoe -> Map.entry(orgnummer, perMiljoe)))
                                .collectMap(Map.Entry::getKey, Map.Entry::getValue),
                        Flux.fromIterable(kodeverk)
                                .flatMap(kverk -> kodeverkConsumer.getKodeverkByName(kverk)
                                        .map(kodeverkMap -> Map.entry(kverk, kodeverkMap)))
                                .collectMap(Map.Entry::getKey, Map.Entry::getValue))
                .map(tuple -> {
                    var status = new StringBuilder();
                    var organisasjonerFraMiljoe = tuple.getT1();
                    var kodeverkIFellesKodeverk = tuple.getT2();
                    bestilling.getAareg().forEach(aareg -> {
                        if (isNull(aareg.getAnsettelsesPeriode()) || isNull(aareg.getAnsettelsesPeriode().getFom())) {
                            status.append("Arbeidsforhold mangler ansettelsesPeriode.fom.%n".formatted());
                        }
                        if (isNull(aareg.getArbeidsgiver())) {
                            status.append("Arbeidsforhold mangler arbeidsgiver.%n".formatted());
                        } else if (aareg.getArbeidsgiver() instanceof RsOrganisasjon org && isBlank(org.getOrgnummer())) {
                            status.append("Arbeidsgiver mangler orgnummer.%n".formatted());
                        }
                        if (isNull(aareg.getArbeidsforholdstype())) {
                            status.append("Arbeidsforhold mangler arbeidsforholdstype.%n".formatted());
                        } else if (!kodeverkIFellesKodeverk.get("Arbeidsforholdstyper").containsKey(aareg.getArbeidsforholdstype())) {
                            status.append("Arbeidsforholdstype %s finnes ikke i kodeverk \"Arbeidsforholdstyper\".%n".formatted(aareg.getArbeidsforholdstype()));
                        }
                        if (isNull(aareg.getArbeidsavtale())) {
                            status.append("Arbeidsforhold mangler arbeidsavtale.%n".formatted());
                        } else if (isNull(aareg.getArbeidsavtale().getYrke())) {
                            status.append("Arbeidsforhold mangler yrke.%n".formatted());
                        } else if (!kodeverkIFellesKodeverk.get("Yrker").containsKey(aareg.getArbeidsavtale().getYrke())) {
                            status.append("Yrke %s finnes ikke i kodeverket \"Yrker\".%n".formatted(aareg.getArbeidsavtale().getYrke()));
                        }
                        if ("maritimtArbeidsforhold".equals(aareg.getArbeidsforholdstype()) && aareg.getFartoy().isEmpty()) {
                            status.append("Maritimt arbeidsforhold mangler fartøy.%n".formatted());
                        }
                        aareg.getFartoy().forEach(fartoy -> {
                            if (isNull(fartoy.getFartsomraade())) {
                                status.append("Arbeidsforhold mangler fartøy.fartsområde.%n".formatted());
                            } else if (!kodeverkIFellesKodeverk.get("Fartsområder").containsKey(fartoy.getFartsomraade())) {
                                status.append("Fartsområde %s finnes ikke i kodeverket \"Fartsområder\".%n".formatted(fartoy.getFartsomraade()));
                            }
                            if (isNull(fartoy.getSkipsregister())) {
                                status.append("Arbeidsforhold mangler fartøy.skipsregister.%n".formatted());
                            } else if (!kodeverkIFellesKodeverk.get("Skipsregistre").containsKey(fartoy.getSkipsregister())) {
                                status.append("Skipsregister %s finnes ikke i kodeverket \"Skipsregistre\".%n".formatted(fartoy.getSkipsregister()));
                            }
                            if (isNull(fartoy.getSkipstype())) {
                                status.append("Arbeidsforhold mangler fartøy.skipstype.%n".formatted());
                            } else if (!kodeverkIFellesKodeverk.get("Skipstyper").containsKey(fartoy.getSkipstype())) {
                                status.append("Skipstype %s finnes ikke i kodeverket \"Skipstyper\".%n".formatted(fartoy.getSkipstype()));
                            }
                        });
                    });
                    organisasjoner.forEach(orgnummer -> validerArbeidsgiver(orgnummer,
                            organisasjonerFraMiljoe.getOrDefault(orgnummer, Map.of()), bestilling.getEnvironments(), status));
                    return status.toString();
                })
                .filter(status -> !status.isEmpty());
    }

    private void validerArbeidsgiver(String orgnummer, Map<String, OrganisasjonFraMiljoeDTO> organisasjonPerMiljoe,
                                     Set<String> miljoer, StringBuilder status) {

        if (organisasjonPerMiljoe.isEmpty()) {
            status.append("Arbeidsgiver med orgnummer %s finnes ikke i noen miljøer.%n".formatted(orgnummer));
            return;
        }

        var ikkeTreffMiljoer = miljoer.stream()
                .filter(miljoe -> !organisasjonPerMiljoe.containsKey(miljoe))
                .toList();
        if (!ikkeTreffMiljoer.isEmpty()) {
            status.append("Arbeidsgiver med orgnummer %s finnes ikke i miljøene [%s].%n"
                    .formatted(orgnummer, String.join(", ", ikkeTreffMiljoer)));
        }

        for (var miljoe : miljoer) {
            var organisasjon = organisasjonPerMiljoe.get(miljoe);
            if (nonNull(organisasjon)) {
                var enhetstype = organisasjon.getEnhetstype();
                if (isBlank(enhetstype)) {
                    status.append("Arbeidsgiver med orgnummer %s mangler enhetstype i miljø %s.%n"
                            .formatted(orgnummer, miljoe));
                } else if (!GYLDIGE_ENHETSTYPER.contains(enhetstype)) {
                    status.append("Arbeidsgiver med orgnummer %s har enhetstype %s i miljø %s. Forventet BEDR eller AAFY.%n"
                            .formatted(orgnummer, enhetstype, miljoe));
                }
            }
        }
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress, BestillingProgress::getAaregStatus,
                BestillingProgress::setAaregStatus, status);
    }

    private Mono<String> sendArbeidsforhold(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson,
                                            Set<String> miljoer) {

        return Flux.fromIterable(miljoer)
                .flatMap(miljoe -> aaregConsumer.hentArbeidsforhold(dollyPerson.getIdent(), miljoe))
                .flatMap(eksisterende -> doInsertOrUpdate(dollyPerson.getIdent(),
                        bestilling.getAareg(), eksisterende, dollyPerson.isOpprettEndre()))
                .doOnNext(status ->
                        log.info("AAREG respons: {}", status))
                .map(reply -> decodeStatus(reply.getMiljoe(), reply))
                .collect(Collectors.joining(","))
                .flatMap(status -> transactionHelperService.persister(bestilling.getId(), bestilling)
                        .thenReturn(status));
    }

    private Flux<ArbeidsforholdRespons> doInsertOrUpdate(String ident, List<RsAareg> request,
                                                         ArbeidsforholdRespons eksisterendeArbeidsforhold,
                                                         boolean isOpprettEndre) {

        var miljoe = eksisterendeArbeidsforhold.getMiljoe();
        var eksisterende = eksisterendeArbeidsforhold.getEksisterendeArbeidsforhold();
        var context = MappingContextUtils.getMappingContext();
        context.setProperty(IDENT, ident);
        var tempId = new AtomicInteger(0);
        var bestilteArbeidsforhold = request.stream()
                .filter(aareg -> nonNull(aareg.getArbeidsgiver()))
                .map(aareg -> {
                    aareg.setTempId(tempId.incrementAndGet());
                    return aareg;
                })
                .collect(Collectors.toMap(RsAareg::hashCode, aareg -> mapperFacade.map(aareg, Arbeidsforhold.class, context)));

        var antallArbeidsforhold = new AtomicInteger(getMaxArbeidsforholdId(eksisterende));

        return Flux.fromIterable(request)
                .flatMap(arbeidsforhold -> {
                    if (eksisterende.stream().anyMatch(eksisterende1 -> isEqualArbeidsforhold(eksisterende1,
                            bestilteArbeidsforhold.get(arbeidsforhold.hashCode()), arbeidsforhold.getIdentifikasjon()))) {
                        appendArbeidsforholdId(bestilteArbeidsforhold.get(arbeidsforhold.hashCode()), false, eksisterende,
                                arbeidsforhold.getIdentifikasjon(), antallArbeidsforhold);
                        return aaregConsumer.endreArbeidsforhold(bestilteArbeidsforhold.get(arbeidsforhold.hashCode()), miljoe)
                                .zipWith(Mono.just(arbeidsforhold));
                    } else if (isOpprettEndre || isNyttArbeidsforhold(eksisterende, bestilteArbeidsforhold.get(arbeidsforhold.hashCode()))) {
                        appendArbeidsforholdId(bestilteArbeidsforhold.get(arbeidsforhold.hashCode()), true, eksisterende,
                                arbeidsforhold.getIdentifikasjon(), antallArbeidsforhold);
                        return aaregConsumer.opprettArbeidsforhold(bestilteArbeidsforhold.get(arbeidsforhold.hashCode()), miljoe)
                                .zipWith(Mono.just(arbeidsforhold));
                    } else {
                        return Flux.just(ArbeidsforholdRespons.builder()
                                        .miljoe(miljoe)
                                        .build())
                                .zipWith(Mono.just(arbeidsforhold));
                    }
                })
                .map(reply -> {

                    if (nonNull(reply.getT1().getError())) {
                        return reply.getT1();
                    } else if (nonNull(reply.getT1().getArbeidsforhold())) {
                        reply.getT2().getIdentifikasjon().put(miljoe, RsAareg.Identifikasjon.builder()
                                .arbeidsforholdId(reply.getT1().getArbeidsforhold().getArbeidsforholdId())
                                .navArbeidsforholdId(reply.getT1().getArbeidsforhold().getNavArbeidsforholdId())
                                .build());
                    }
                    return reply.getT1();
                });
    }

    private String decodeStatus(String miljoe, ArbeidsforholdRespons reply) {
        log.info("AAREG respons fra miljø {} : {} ", miljoe, reply);
        return "%s: arbforhold=%s$%s".formatted(
                miljoe,
                nonNull(reply.getArbeidsforhold()) ? reply.getArbeidsforhold().getArbeidsforholdId() : "1",
                isNull(reply.getError()) ? "OK" : errorStatusDecoder.decodeThrowable(reply.getError())
        );
    }
}
