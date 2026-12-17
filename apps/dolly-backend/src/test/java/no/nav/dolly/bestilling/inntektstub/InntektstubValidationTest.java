package no.nav.dolly.bestilling.inntektstub;

import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.dolly.bestilling.inntektstub.mapper.ValideringRequestMappingStrategy;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.mapper.utils.MapperTestUtils;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.InntektMultiplierWrapper;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekt;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekter;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntektsinformasjon;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsTilleggsinformasjon;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static java.util.Objects.isNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InntektstubValidationTest {

    private final InntektstubConsumer consumer = mock(InntektstubConsumer.class);
    private final InntektstubClient client = new InntektstubClient(consumer,
            MapperTestUtils.createMapperFacadeForMappingStrategy(new ValideringRequestMappingStrategy()),
            mock(TransactionHelperService.class));

    @Test
    void shouldSkipEndpointWhenNoIncomeIsRequested() {

        StepVerifier.create(client.validate(new RsDollyUtvidetBestilling())).verifyComplete();

        verifyNoInteractions(consumer);
    }

    @Test
    void shouldValidateEveryIncomeForEveryRequestedPeriod() {

        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setInntekter(List.of(RsInntekter.builder()
                .perioder(List.of(YearMonth.of(2025, 1), YearMonth.of(2024, 12)))
                .inntektsliste(List.of(inntekt("fastloenn"), inntekt("bonus")))
                .build()));
        when(consumer.validerInntekter(any())).thenReturn(Mono.just(Map.of(
                "beskrivelse", List.of("fastloenn", "bonus"),
                "inngaarIGrunnlagForTrekk", List.of("false"),
                "antall", List.of("<UTFYLT>"),
                "fordel", List.of("<TOM>", "kontantytelse"))));

        var validation = client.validate(bestilling);
        verifyNoInteractions(consumer);
        StepVerifier.create(validation).verifyComplete();

        var captor = ArgumentCaptor.forClass(ValideringRequest.class);
        verify(consumer, times(4)).validerInntekter(captor.capture());
        assertThat(captor.getAllValues()).extracting(ValideringRequest::getMaaned)
                .containsExactly("2025-01", "2025-01", "2024-12", "2024-12");
        assertThat(captor.getAllValues()).extracting(ValideringRequest::getBeskrivelse)
                .containsExactly("fastloenn", "bonus", "fastloenn", "bonus");
    }

    @Test
    void shouldValidateEveryIncomeAndAdditionalInformationEquivalently() {

        var pension = RsInntekt.builder()
                .inntektstype(RsInntekt.InntektType.PENSJON_ELLER_TRYGD)
                .beskrivelse("alderspensjon")
                .tilleggsinformasjon(RsTilleggsinformasjon.builder()
                        .pensjon(RsTilleggsinformasjon.AldersUfoereEtterlatteAvtalefestetOgKrigspensjon.builder()
                                .grunnpensjonsbeloep(100_000.0)
                                .pensjonsgrad(100)
                                .tidsrom(RsTilleggsinformasjon.Periode.builder()
                                        .startdato(LocalDateTime.of(2024, 1, 1, 6, 0))
                                        .sluttdato(LocalDateTime.of(2024, 12, 31, 6, 0))
                                        .build())
                                .build())
                        .build())
                .build();
        var inntekter = List.of(inntekt("fastloenn"), pension);
        var modernBestilling = new RsDollyUtvidetBestilling();
        modernBestilling.setInntekter(List.of(RsInntekter.builder()
                .perioder(List.of(YearMonth.of(2025, 1), YearMonth.of(2024, 12), YearMonth.of(2024, 11)))
                .inntektsliste(inntekter)
                .build()));
        var legacyBestilling = legacyBestilling("2025-01", 3);
        legacyBestilling.getInntektstub().getInntektsinformasjon().getFirst().setInntektsliste(inntekter);
        when(consumer.validerInntekter(any())).thenReturn(Mono.just(Map.of(
                "beskrivelse", List.of("fastloenn", "alderspensjon"),
                "tilleggsinformasjonstype", List.of("<TOM>", "AldersUfoereEtterlatteAvtalefestetOgKrigspensjon"))));

        StepVerifier.create(client.validate(modernBestilling)).verifyComplete();
        StepVerifier.create(client.validate(legacyBestilling)).verifyComplete();

        var captor = ArgumentCaptor.forClass(ValideringRequest.class);
        verify(consumer, times(12)).validerInntekter(captor.capture());
        var requests = captor.getAllValues();
        assertThat(requests.subList(0, 6)).usingRecursiveComparison().isEqualTo(requests.subList(6, 12));
        assertThat(requests.subList(0, 6)).extracting(ValideringRequest::getMaaned)
                .containsExactly("2025-01", "2025-01", "2024-12", "2024-12", "2024-11", "2024-11");
        assertThat(requests.subList(0, 6)).extracting(ValideringRequest::getBeskrivelse)
                .containsExactly("fastloenn", "alderspensjon", "fastloenn", "alderspensjon", "fastloenn", "alderspensjon");
        assertThat(requests.get(1).getPensjonTidsromStart()).isEqualTo("2024-01-01");
        assertThat(requests.get(1).getPensjonTidsromSlutt()).isEqualTo("2024-12-31");
        assertThat(requests.get(1).getGrunnpensjonsbeloep()).isEqualTo("100000.0");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = 3)
    void shouldExpandLegacyIncomeMonthsAndDefaultToOne(Integer antallMaaneder) {

        var bestilling = legacyBestilling("2025-01", antallMaaneder);
        when(consumer.validerInntekter(any())).thenReturn(Mono.just(Map.of("beskrivelse", List.of("fastloenn"))));

        StepVerifier.create(client.validate(bestilling)).verifyComplete();

        var captor = ArgumentCaptor.forClass(ValideringRequest.class);
        verify(consumer, times(isNull(antallMaaneder) ? 1 : antallMaaneder)).validerInntekter(captor.capture());
        var expectedMonths = isNull(antallMaaneder) ? List.of("2025-01") : List.of("2025-01", "2024-12", "2024-11");
        assertThat(captor.getAllValues()).extracting(ValideringRequest::getMaaned)
                .containsExactlyElementsOf(expectedMonths);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldReportMissingRequiredAndInvalidOptionalValuesWithIncomePath(boolean legacy) {

        var bestilling = bestilling(inntekt("ugyldig"), legacy);
        var sti = legacy ? "inntektstub.inntektsinformasjon[0]" : "inntekter[0]";
        when(consumer.validerInntekter(any())).thenReturn(Mono.just(Map.of(
                "beskrivelse", List.of("<TOM>", "fastloenn"),
                "fordel", List.of("kontantytelse"),
                "antall", List.of("<UTFYLT>"),
                "skatteOgAvgiftsregel", List.of("<TOM>", "<UTFYLT>"))));

        StepVerifier.create(client.validate(bestilling))
                .assertNext(feil -> assertThat(feil)
                        .contains(sti + ".inntektsliste[0].beskrivelse (2025-01)")
                        .contains(sti + ".inntektsliste[0].fordel (2025-01)")
                        .doesNotContain(".antall", ".skatteOgAvgiftsregel"))
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldRejectMissingRequiredIncomeDescription(boolean legacy) {

        when(consumer.validerInntekter(any())).thenReturn(Mono.just(Map.of("beskrivelse", List.of("fastloenn"))));

        StepVerifier.create(client.validate(bestilling(inntekt(null), legacy)))
                .assertNext(feil -> assertThat(feil).contains(".beskrivelse (2025-01)"))
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldRejectFalseWhenOnlyTrueIsAllowed(boolean legacy) {

        when(consumer.validerInntekter(any())).thenReturn(Mono.just(Map.of(
                "inngaarIGrunnlagForTrekk", List.of("true"))));

        StepVerifier.create(client.validate(bestilling(inntekt("fastloenn"), legacy)))
                .assertNext(feil -> assertThat(feil).contains(".inngaarIGrunnlagForTrekk"))
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void shouldPropagateEndpointFailureRatherThanReportSuccessfulValidation(boolean legacy) {

        var failure = new IllegalStateException("Inntektstub er utilgjengelig");
        when(consumer.validerInntekter(any())).thenReturn(Mono.error(failure));

        StepVerifier.create(client.validate(bestilling(inntekt("fastloenn"), legacy)))
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(failure))
                .verify();
    }

    @Test
    void shouldRejectMissingPeriodsWithoutCallingEndpoint() {

        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setInntekter(List.of(RsInntekter.builder().inntektsliste(List.of(inntekt("fastloenn"))).build()));

        StepVerifier.create(client.validate(bestilling))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(DollyFunctionalException.class)
                        .hasMessageContaining("periode"))
                .verify();
        verifyNoInteractions(consumer);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "2025-13", "ugyldig"})
    void shouldRejectInvalidLegacyMonth(String sisteMaaned) {

        StepVerifier.create(client.validate(legacyBestilling(sisteMaaned, 1)))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(DollyFunctionalException.class)
                        .hasMessageContaining("sisteAarMaaned"))
                .verify();
        verifyNoInteractions(consumer);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void shouldRejectNonPositiveLegacyMonthCount(int antallMaaneder) {

        StepVerifier.create(client.validate(legacyBestilling("2025-01", antallMaaneder)))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(DollyFunctionalException.class)
                        .hasMessageContaining("antallMaaneder"))
                .verify();
        verifyNoInteractions(consumer);
    }

    private RsInntekt inntekt(String beskrivelse) {

        return RsInntekt.builder().inntektstype(RsInntekt.InntektType.LOENNSINNTEKT)
                .beskrivelse(beskrivelse).inngaarIGrunnlagForTrekk(false).antall(0.0).build();
    }

    private RsDollyUtvidetBestilling bestilling(RsInntekt inntekt, boolean legacy) {

        if (legacy) {
            var bestilling = legacyBestilling("2025-01", null);
            bestilling.getInntektstub().getInntektsinformasjon().getFirst().setInntektsliste(List.of(inntekt));
            return bestilling;
        }

        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setInntekter(List.of(RsInntekter.builder()
                .perioder(List.of(YearMonth.of(2025, 1)))
                .inntektsliste(List.of(inntekt)).build()));
        return bestilling;
    }

    private RsDollyUtvidetBestilling legacyBestilling(String sisteMaaned, Integer antallMaaneder) {

        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setInntektstub(InntektMultiplierWrapper.builder()
                .inntektsinformasjon(List.of(RsInntektsinformasjon.builder()
                        .sisteAarMaaned(sisteMaaned).antallMaaneder(antallMaaneder)
                        .inntektsliste(List.of(inntekt("fastloenn"))).build()))
                .build());
        return bestilling;
    }
}
