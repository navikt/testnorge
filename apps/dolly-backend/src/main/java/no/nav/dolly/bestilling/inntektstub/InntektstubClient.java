package no.nav.dolly.bestilling.inntektstub;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.inntektstub.domain.Inntektsinformasjon;
import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.InntektMultiplierWrapper;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekt;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntektsinformasjon;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.getInfoVenter;
import static no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper.INNTK;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.truncate;

@Slf4j
@Service
@RequiredArgsConstructor
public class InntektstubClient implements ValidationClientRegister {

    private static final DateTimeFormatter YEAR_MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final int MAX_STATUS_LEN = 200;
    private static final String PERIODE = "periode";

    private final InntektstubConsumer inntektstubConsumer;
    private final MapperFacade mapperFacade;
    private final TransactionHelperService transactionHelperService;

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        return Mono.just(bestilling)
                .flatMap(_ -> {
                    if (dollyPerson.isTestnorgeIdent()) {
                        return importFraTenor(dollyPerson, progress);
                    } else {
                        return !bestilling.getInntekter().isEmpty() ||
                               nonNull(bestilling.getInntektstub()) && !bestilling.getInntektstub().getInntektsinformasjon().isEmpty() ?
                                oppdaterStatus(progress, getInfoVenter(INNTK.getBeskrivelse()))
                                        .then(Mono.just("")) :
                                Mono.just("");
                    }
                })
                .flatMap(status -> {

                    if (!bestilling.getInntekter().isEmpty()) {
                        return mapInntekterData(bestilling.getInntekter(), dollyPerson)
                                .zipWith(Mono.just(status));

                    } else if (nonNull(bestilling.getInntektstub()) && !bestilling.getInntektstub().getInntektsinformasjon().isEmpty()) {
                        return mapInntektsinformasjonWrapper(bestilling.getInntektstub(), dollyPerson)
                                .zipWith(Mono.just(status));
                    }
                    return Mono.just("").zipWith(Mono.just(status));
                })
                .map(tuple -> {
                    if (isBlank(tuple.getT2())) {
                        return tuple.getT1();
                    } else if (isBlank(tuple.getT1())) {
                        return tuple.getT2();
                    } else {
                        return "%s,%s".formatted(tuple.getT2(), tuple.getT1());
                    }
                })
                .flatMap(status -> status.length() > 1 ? oppdaterStatus(progress, status) : Mono.empty());
    }

    private Mono<String> mapInntekterData(List<no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekter> inntekter, DollyPerson dollyPerson) {

        var nyeInntekter = inntekter.stream()
                .flatMap(inntekt -> inntekt.getPerioder().stream()
                        .map(periode -> {
                            var context = MappingContextUtils.getMappingContext();
                            context.setProperty("ident", dollyPerson.getIdent());
                            context.setProperty(PERIODE, periode);
                            return mapperFacade.map(inntekt, Inntektsinformasjon.class, context);
                        }))
                .toList();

        return oppdaterInntektstub(dollyPerson, nyeInntekter);
    }

    private Mono<String> mapInntektsinformasjonWrapper(InntektMultiplierWrapper warpper, DollyPerson dollyPerson) {

        var nyeInntekter = warpper.getInntektsinformasjon().stream()
                .flatMap(inntekter -> {
                    var sisteAarMaaned = YearMonth.parse(inntekter.getSisteAarMaaned(), YEAR_MONTH_FORMAT);
                    return LongStream.range(0, nonNull(inntekter.getAntallMaaneder()) ?
                                    inntekter.getAntallMaaneder() : 1)
                            .mapToObj(sisteAarMaaned::minusMonths)
                            .map(yearMonth -> {
                                var context = MappingContextUtils.getMappingContext();
                                context.setProperty("ident", dollyPerson.getIdent());
                                context.setProperty(PERIODE, yearMonth);
                                return mapperFacade.map(inntekter, Inntektsinformasjon.class, context);
                            });
                })
                .toList();

        return oppdaterInntektstub(dollyPerson, nyeInntekter);
    }

    private @NonNull Mono<String> oppdaterInntektstub(DollyPerson dollyPerson, List<Inntektsinformasjon> nyInntektsinformasjon) {
        return inntektstubConsumer.getInntekter(dollyPerson.getIdent())
                .collectList()
                .flatMap(eksisterende ->
                        Flux.fromIterable(nyInntektsinformasjon)
                                .filter(nyinntekt ->
                                        eksisterende.stream().noneMatch(entry ->
                                                nyinntekt.getAarMaaned().equals(entry.getAarMaaned()) &&
                                                nyinntekt.getVirksomhet().equals(entry.getVirksomhet()) &&
                                                entry.getInntektsliste().stream().anyMatch(gammelt -> nyinntekt.getInntektsliste().contains(gammelt))))
                                .collectList()
                                .flatMapMany(inntektstubConsumer::postInntekter)
                                .collectList()
                                .map(inntekter -> {
                                    log.info("Inntektstub respons {}", inntekter);
                                    return inntekter.stream()
                                            .map(Inntektsinformasjon::getFeilmelding)
                                            .noneMatch(StringUtils::isNotBlank) ? "Oppretting: OK" :
                                            inntekter.stream()
                                                    .map(Inntektsinformasjon::getFeilmelding)
                                                    .filter(StringUtils::isNotBlank)
                                                    .map(ErrorStatusDecoder::encodeStatus)
                                                    .map("Oppretting: Feil= %s"::formatted)
                                                    .distinct()
                                                    .collect(Collectors.joining(","));
                                }));
    }

    private Mono<String> importFraTenor(DollyPerson dollyPerson, BestillingProgress progress) {

        return inntektstubConsumer.sjekkImporterInntekt(dollyPerson.getIdent(), true)
                .flatMap(checkResponse -> {
                    if (checkResponse.getStatus().is2xxSuccessful()) {
                        return oppdaterStatus(progress, getInfoVenter(INNTK.getBeskrivelse()))
                                .then(inntektstubConsumer.sjekkImporterInntekt(dollyPerson.getIdent(), false)
                                        .flatMap(importResponse -> {
                                            if (importResponse.getStatus().is2xxSuccessful()) {
                                                log.info("Import av inntektsdata fra Tenor for {} utført", dollyPerson.getIdent());
                                                return Mono.just("Import: OK");
                                            } else {
                                                log.error("Import av inntektsdata fra Tenor for {} feilet: {}",
                                                        dollyPerson.getIdent(), importResponse.getMessage());
                                                return Mono.just("Import: " + ErrorStatusDecoder.encodeStatus(
                                                        "Henting av inntektsdata fra Skatt feilet: " + importResponse.getMessage()));
                                            }
                                        }));
                    } else {
                        log.info("Inntekt for {} finnes ikke i Tenor.", dollyPerson.getIdent());
                        return Mono.just("");
                    }
                });
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress, BestillingProgress::setInntektstubStatus,
                truncate(status, MAX_STATUS_LEN));
    }

    @Override
    public void release(List<String> identer) {

        inntektstubConsumer.deleteInntekter(identer)
                .subscribe(_ -> log.info("Slettet identer fra Inntektstub"));
    }

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("inntekter",
                "inntektstub");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {

        return Flux.defer(() -> {
                    if (!bestilling.getInntekter().isEmpty()) {
                        return Flux.fromIterable(bestilling.getInntekter())
                                .index()
                                .concatMap(entry -> {
                                    var inntekter = entry.getT2();
                                    var sti = "inntekter[%d].inntektsliste".formatted(entry.getT1());
                                    if (inntekter.getPerioder().isEmpty()) {
                                        return Flux.error(new DollyFunctionalException(
                                                "Du må oppgi minst én periode for inntekter[%d].".formatted(entry.getT1())));
                                    }
                                    return Flux.fromIterable(inntekter.getPerioder())
                                            .concatMap(periode -> validerInntektsliste(inntekter.getInntektsliste(), periode, sti));
                                });
                    }
                    if (isNull(bestilling.getInntektstub())) {
                        return Flux.<String>empty();
                    }
                    return Flux.fromIterable(bestilling.getInntektstub().getInntektsinformasjon())
                            .index()
                            .concatMap(entry -> validerInntektsinformasjon(entry.getT2(), entry.getT1()));
                })
                .distinct()
                .collect(Collectors.joining("\n"))
                .filter(StringUtils::isNotBlank);
    }

    private Flux<String> validerInntektsinformasjon(RsInntektsinformasjon inntekter, long index) {

        var sti = "inntektstub.inntektsinformasjon[%d]".formatted(index);
        var antallMaaneder = nonNull(inntekter.getAntallMaaneder()) ? inntekter.getAntallMaaneder() : 1;
        if (antallMaaneder < 1) {
            return Flux.error(new DollyFunctionalException("%s.antallMaaneder må være minst 1.".formatted(sti)));
        }

        YearMonth sisteMaaned;
        try {
            sisteMaaned = YearMonth.parse(Objects.toString(inntekter.getSisteAarMaaned(), ""), YEAR_MONTH_FORMAT);
        } catch (DateTimeParseException exception) {
            return Flux.error(new DollyFunctionalException(
                    "%s.sisteAarMaaned må ha formatet yyyy-MM.".formatted(sti), exception));
        }
        return Flux.fromStream(LongStream.range(0, antallMaaneder).mapToObj(sisteMaaned::minusMonths))
                .concatMap(periode -> validerInntektsliste(inntekter.getInntektsliste(), periode, sti + ".inntektsliste"));
    }

    private Flux<String> validerInntektsliste(List<RsInntekt> inntekter, YearMonth periode, String sti) {

        return Flux.fromIterable(inntekter)
                .index()
                .concatMap(entry -> {
                    var context = MappingContextUtils.getMappingContext();
                    context.setProperty(PERIODE, periode);
                    var request = mapperFacade.map(entry.getT2(), ValideringRequest.class, context);
                    return inntektstubConsumer.validerInntekter(request)
                            .flatMapIterable(gyldigeVerdier -> finnValideringsfeil(request, gyldigeVerdier,
                                    "%s[%d]".formatted(sti, entry.getT1())));
                });
    }

    private List<String> finnValideringsfeil(ValideringRequest request, Map<String, List<String>> gyldigeVerdier, String sti) {

        var properties = PropertyAccessorFactory.forBeanPropertyAccess(request);
        return gyldigeVerdier.entrySet().stream()
                .filter(entry -> {
                    var verdi = Objects.toString(properties.getPropertyValue(entry.getKey()), null);
                    if (isBlank(verdi) || "<TOM>".equals(verdi)) {
                        return !entry.getValue().contains("<TOM>");
                    }
                    return !entry.getValue().contains("<UTFYLT>") && !entry.getValue().contains(verdi);
                })
                .map(entry -> "Ugyldig eller manglende verdi for %s.%s (%s)."
                        .formatted(sti, entry.getKey(), request.getMaaned()))
                .toList();
    }
}
