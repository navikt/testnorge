package no.nav.dolly.bestilling.inntektstub.mapper;

import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.inntektstub.domain.Inntekt;
import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.mapper.utils.MapperTestUtils;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValideringRequestMappingStrategyTest {

    private final MapperFacade mapper = MapperTestUtils.createMapperFacadeForMappingStrategy(
            new ValideringRequestMappingStrategy());
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void shouldMapIncomeFieldsWithoutLosingFalseOrZero() {

        var source = RsInntekt.builder()
                .inntektstype(RsInntekt.InntektType.LOENNSINNTEKT)
                .inngaarIGrunnlagForTrekk(false)
                .utloeserArbeidsgiveravgift(true)
                .fordel("kontantytelse")
                .skatteOgAvgiftsregel("nettoloenn")
                .beskrivelse("fastloenn")
                .antall(0.0)
                .skattemessigBosattILand("NO")
                .opptjeningsland("SE")
                .build();

        var result = map(source);

        assertThat(result.getMaaned()).isEqualTo("2025-01");
        assertThat(result.getInntektstype()).isEqualTo(Inntekt.InntektType.LOENNSINNTEKT);
        assertThat(result.getInngaarIGrunnlagForTrekk()).isFalse();
        assertThat(result.getUtloeserArbeidsgiveravgift()).isTrue();
        assertThat(result.getFordel()).isEqualTo("kontantytelse");
        assertThat(result.getSkatteOgAvgiftsregel()).isEqualTo("nettoloenn");
        assertThat(result.getBeskrivelse()).isEqualTo("fastloenn");
        assertThat(result.getAntall()).isEqualTo("0.0");
        assertThat(result.getSkattemessigBosattILand()).isEqualTo("NO");
        assertThat(result.getOpptjeningsland()).isEqualTo("SE");
        assertThat(result.getTilleggsinformasjonstype()).isNull();
        assertThat(result.getGrunnpensjonsbeloep()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "bilOgBaat, BilOgBaat",
            "bonusFraForsvaret, BonusFraForsvaret",
            "dagmammaIEgenBolig, DagmammaIEgenBolig",
            "etterbetalingsperiode, Periode",
            "inntektPaaNorskKontinentalsokkel, NorskKontinentalsokkel",
            "livrente, Livrente",
            "lottOgPart, LottOgPartInnenFiske",
            "nettoloenn, Nettoloennsordning",
            "pensjon, AldersUfoereEtterlatteAvtalefestetOgKrigspensjon",
            "reiseKostOgLosji, ReiseKostOgLosji",
            "inntjeningsforhold, SpesielleInntjeningsforhold",
            "utenlandskArtist, UtenlandskArtist"
    })
    void shouldMapEveryAdditionalInformationType(String field, String expectedType) {

        var source = jsonMapper.readValue("""
                {"tilleggsinformasjon": {"%s": {}}}
                """.formatted(field), RsInntekt.class);

        assertThat(map(source).getTilleggsinformasjonstype()).isEqualTo(expectedType);
    }

    @Test
    void shouldFlattenPensionAmountsAndDates() {

        var source = jsonMapper.readValue("""
                {
                  "tilleggsinformasjon": {
                    "pensjon": {
                      "grunnpensjonsbeloep": 100000.5,
                      "tilleggspensjonsbeloep": 20000,
                      "heravEtterlattepensjon": 0,
                      "ufoeregrad": 50,
                      "pensjonsgrad": 100,
                      "tidsrom": {
                        "startdato": "2024-01-01T06:00:00",
                        "sluttdato": "2024-12-31T06:00:00"
                      }
                    }
                  }
                }
                """, RsInntekt.class);

        var result = map(source);

        assertThat(result.getGrunnpensjonsbeloep()).isEqualTo("100000.5");
        assertThat(result.getTilleggspensjonsbeloep()).isEqualTo("20000.0");
        assertThat(result.getHeravEtterlattepensjon()).isEqualTo("0.0");
        assertThat(result.getUfoeregrad()).isEqualTo("50");
        assertThat(result.getPensjonsgrad()).isEqualTo("100");
        assertThat(result.getPensjonTidsromStart()).isEqualTo("2024-01-01");
        assertThat(result.getPensjonTidsromSlutt()).isEqualTo("2024-12-31");
    }

    @Test
    void shouldFlattenAdditionalInformationPeriodsAndPreserveMissingDates() {

        var source = jsonMapper.readValue("""
                {
                  "tilleggsinformasjon": {
                    "etterbetalingsperiode": {"startdato": "2024-02-01T06:00:00"}
                  }
                }
                """, RsInntekt.class);

        var result = map(source);

        assertThat(result.getEtterbetalingsperiodeStart()).isEqualTo("2024-02-01");
        assertThat(result.getEtterbetalingsperiodeSlutt()).isNull();
    }

    @ParameterizedTest
    @CsvSource({
            "bonusFraForsvaret, aaretUtbetalingenGjelderFor, 2024",
            "inntjeningsforhold, inntjeningsforhold, utenriks",
            "reiseKostOgLosji, persontype, pendler"
    })
    void shouldFlattenAdditionalInformationText(String type, String field, String value) {

        var source = jsonMapper.readValue("""
                {"tilleggsinformasjon": {"%s": {"%s": "%s"}}}
                """.formatted(type, field, value), RsInntekt.class);

        var result = jsonMapper.valueToTree(map(source));

        assertThat(result.path(field).asString()).isEqualTo(value);
    }

    @Test
    void shouldRejectMultipleAdditionalInformationTypes() {

        var source = jsonMapper.readValue("""
                {"tilleggsinformasjon": {"bilOgBaat": {}, "pensjon": {}}}
                """, RsInntekt.class);

        assertThatThrownBy(() -> map(source))
                .isInstanceOf(DollyFunctionalException.class);
    }

    private ValideringRequest map(RsInntekt source) {

        var context = MappingContextUtils.getMappingContext();
        context.setProperty("periode", YearMonth.of(2025, 1));
        return mapper.map(source, ValideringRequest.class, context);
    }
}
