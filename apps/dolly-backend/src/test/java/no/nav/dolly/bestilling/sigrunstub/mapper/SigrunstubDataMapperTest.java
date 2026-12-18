package no.nav.dolly.bestilling.sigrunstub.mapper;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import ma.glasnost.orika.MapperFacade;
import ma.glasnost.orika.MappingContext;
import ma.glasnost.orika.impl.DefaultMapperFactory;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubPensjonsgivendeInntektRequest;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubSummertskattegrunnlagRequest;
import no.nav.dolly.config.JsonMapperConfig;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.mapper.strategy.OffsetDateTimeCustomMapping;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsPensjonsgivendeForFolketrygden;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsSummertSkattegrunnlag;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Aksjesparekonto;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Eiendom;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Generisk;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Kjoeretoey;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Konto;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.LoennOgTilsvarendeYtelser;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Spesifisering;
import no.nav.testnav.libs.reactivecore.config.JacksonAutoConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.util.ReflectionTestUtils.getField;

class SigrunstubDataMapperTest {

    private static final String IDENT = "test-ident";

    private final JsonMapper jsonMapper = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .build();

    private MapperFacade mapper;
    private MappingContext context;

    @BeforeEach
    void setUp() {

        var factory = new DefaultMapperFactory.Builder()
                .mappingContextFactory(MappingContextUtils.getMappingContextFactory())
                .build();
        factory.getConverterFactory().registerConverter(new OffsetDateTimeCustomMapping());
        new SigrunstubDataMapper(jsonMapper).register(factory);
        mapper = factory.getMapperFacade();
        context = MappingContextUtils.getMappingContext();
        context.setProperty("ident", IDENT);
    }

    @ParameterizedTest
    @MethodSource("testdataEiere")
    void shouldMapPensjonsgivendeInntektAndResolveTestdataEier(String testdataEier, String expectedEier) {

        var source = RsPensjonsgivendeForFolketrygden.builder()
                .inntektsaar("2025")
                .testdataEier(testdataEier)
                .pensjonsgivendeInntekt(List.of(
                        Map.of(
                                "skatteordning", "FASTLAND",
                                "pensjonsgivendeInntektAvLoennsinntekt", 450_000,
                                "pensjonsgivendeInntektAvNaeringsinntekt", 75_000),
                        Map.of(
                                "skatteordning", "SVALBARD",
                                "pensjonsgivendeInntektAvLoennsinntekt", 100_000)))
                .build();

        var result = mapper.map(source, SigrunstubPensjonsgivendeInntektRequest.class, context);

        assertThat(result.getNorskident()).isEqualTo(IDENT);
        assertThat(result.getInntektsaar()).isEqualTo("2025");
        assertThat(result.getTestdataEier()).isEqualTo(expectedEier);
        assertThat(result.getPensjonsgivendeInntekt()).isEqualTo(jsonMapper.readTree("""
                [
                  {
                    "skatteordning": "FASTLAND",
                    "pensjonsgivendeInntektAvLoennsinntekt": 450000,
                    "pensjonsgivendeInntektAvNaeringsinntekt": 75000
                  },
                  {
                    "skatteordning": "SVALBARD",
                    "pensjonsgivendeInntektAvLoennsinntekt": 100000
                  }
                ]
                """));
    }

    @Test
    void shouldMapSummertSkattegrunnlagWithMixedSpecifications() {

        var kjoeretoey = Kjoeretoey.builder()
                .aarForFoerstegangsregistrering("2020")
                .antattMarkedsverdi(250_000L)
                .antattVerdiSomNytt(400_000L)
                .beloep(3_000_000_000L)
                .eierandel(50.5)
                .fabrikatnavn("Testbil")
                .formuesverdi(200_000L)
                .formuesverdiForFormuesandel(101_000L)
                .registreringsnummer("AB12345")
                .build();
        var konto = Konto.builder()
                .innskudd(4_000_000_000L)
                .bankensNavn("Testbank")
                .erBoligsparekontoIAnnenEOeSStat(true)
                .build();
        var generisk = Generisk.builder()
                .beloep(450_000L)
                .kildebeskrivelse("Testgrunnlag")
                .kildenavn("Testkilde")
                .build();
        var eiendom = Eiendom.builder()
                .eierandel(25.5)
                .eiendommenHarFlereAdresser(true)
                .formuesverdi(5_000_000L)
                .kommunenummer("2100")
                .build();
        var source = RsSummertSkattegrunnlag.builder()
                .ajourholdstidspunkt(LocalDateTime.of(2025, 12, 1, 10, 30))
                .inntektsaar("2025")
                .skatteoppgjoersdato(LocalDate.of(2025, 11, 20))
                .skjermet(true)
                .stadie("fastsatt")
                .grunnlag(List.of(grunnlag("formue", "formuesverdi", 100_000, kjoeretoey, konto)))
                .kildeskattPaaLoennGrunnlag(List.of(grunnlag("inntekt", "loenn", 450_000, generisk)))
                .svalbardGrunnlag(List.of(grunnlag("formue", "eiendom", 5_000_000, eiendom)))
                .build();

        var result = mapper.map(source, SigrunstubSummertskattegrunnlagRequest.Summertskattegrunnlag.class, context);

        assertThat(result.getPersonidentifikator()).isEqualTo(IDENT);
        assertThat(result.getInntektsaar()).isEqualTo("2025");
        assertThat(result.getAjourholdstidspunkt().toLocalDateTime()).isEqualTo(source.getAjourholdstidspunkt());
        assertThat(result.getSkatteoppgjoersdato()).isEqualTo(source.getSkatteoppgjoersdato());
        assertThat(result.getSkjermet()).isTrue();
        assertThat(result.getStadie()).isEqualTo("fastsatt");
        assertThat(result.getGrunnlag()).usingRecursiveComparison().isEqualTo(source.getGrunnlag());
        assertThat(result.getKildeskattPaaLoennGrunnlag()).usingRecursiveComparison()
                .isEqualTo(source.getKildeskattPaaLoennGrunnlag());
        assertThat(result.getSvalbardGrunnlag()).usingRecursiveComparison().isEqualTo(source.getSvalbardGrunnlag());

        var request = SigrunstubSummertskattegrunnlagRequest.builder()
                .summertskattegrunnlag(List.of(result))
                .build();
        var json = jsonMapper.readTree(jsonMapper.writeValueAsString(request))
                .path("summertskattegrunnlag").get(0);

        assertThat(json.path("personidentifikator").asString()).isEqualTo(IDENT);
        assertThat(json.path("grunnlag").get(0).path("spesifisering").get(0).path("type").asString())
                .isEqualTo("Kjoeretoey");
        assertThat(json.path("grunnlag").get(0).path("spesifisering").get(0).path("beloep").longValue())
                .isEqualTo(3_000_000_000L);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("spesifiseringstyper")
    void shouldPreserveSpecificationSubtype(String type, Class<?> expectedClass) {

        var spesifisering = jsonMapper.readValue("{\"type\":\"%s\"}".formatted(type), Spesifisering.class);
        assertThat(getField(spesifisering, "type")).isEqualTo(type);
        var source = RsSummertSkattegrunnlag.builder()
                .inntektsaar("2025")
                .grunnlag(List.of(grunnlag("formue", "testgrunnlag", 100, spesifisering)))
                .build();

        var result = mapper.map(source, SigrunstubSummertskattegrunnlagRequest.Summertskattegrunnlag.class, context);
        var mappedSpesifisering = result.getGrunnlag().getFirst().getSpesifisering().getFirst();

        assertThat(mappedSpesifisering).isExactlyInstanceOf(expectedClass);
        assertThat(getField(mappedSpesifisering, "type")).isEqualTo(type);
        assertThat(mappedSpesifisering).usingRecursiveComparison().isEqualTo(spesifisering);
        var json = jsonMapper.readTree(jsonMapper.writeValueAsString(result));
        assertThat(json.path("grunnlag").get(0).path("spesifisering").get(0).path("type").asString())
                .isEqualTo(type);
    }

    @Test
    void shouldPreserveTypesFromIncomingBestillingThroughOutboundRequest() {

        var productionJsonMapper = new JsonMapperConfig(new JacksonAutoConfiguration().dollyDateTimeModule())
                .jsonMapper();
        var bestilling = productionJsonMapper.readValue("""
                {
                  "sigrunstubSummertSkattegrunnlag": [
                    {
                      "ajourholdstidspunkt": "2024-02-01T06:00:00",
                      "grunnlag": [
                        {
                          "andelOverfoertFraBarn": 1,
                          "beloep": 9500000,
                          "kategori": "inntekt",
                          "spesifisering": [{"type": "LoennOgTilsvarendeYtelser"}],
                          "tekniskNavn": "samletLoennsinntektMedTrygdeavgiftspliktOgMedTrekkplikt"
                        },
                        {
                          "beloep": 600000,
                          "kategori": "",
                          "spesifisering": [{"type": "Aksjesparekonto"}],
                          "tekniskNavn": "formuesverdiForKontanterIAksjesparekonto"
                        }
                      ]
                    }
                  ]
                }
                """, RsDollyUtvidetBestilling.class);

        var grunnlag = bestilling.getSigrunstubSummertSkattegrunnlag().getFirst().getGrunnlag();
        var loenn = grunnlag.getFirst().getSpesifisering().getFirst();
        var aksjesparekonto = grunnlag.get(1).getSpesifisering().getFirst();
        assertThat(loenn).isExactlyInstanceOf(LoennOgTilsvarendeYtelser.class);
        assertThat(loenn.getType()).isEqualTo("LoennOgTilsvarendeYtelser");
        assertThat(getField(loenn, "type")).isEqualTo("LoennOgTilsvarendeYtelser");
        assertThat(aksjesparekonto).isExactlyInstanceOf(Aksjesparekonto.class);
        assertThat(aksjesparekonto.getType()).isEqualTo("Aksjesparekonto");
        assertThat(getField(aksjesparekonto, "type")).isEqualTo("Aksjesparekonto");

        var request = SigrunstubSummertskattegrunnlagRequest.builder()
                .summertskattegrunnlag(mapper.mapAsList(bestilling.getSigrunstubSummertSkattegrunnlag(),
                        SigrunstubSummertskattegrunnlagRequest.Summertskattegrunnlag.class, context))
                .build();
        var json = jsonMapper.readTree(productionJsonMapper.writeValueAsString(request));
        var mappedGrunnlag = json.path("summertskattegrunnlag").get(0).path("grunnlag");
        assertThat(mappedGrunnlag.get(0).path("spesifisering").get(0).path("type").asString())
                .isEqualTo("LoennOgTilsvarendeYtelser");
        assertThat(mappedGrunnlag.get(1).path("spesifisering").get(0).path("type").asString())
                .isEqualTo("Aksjesparekonto");
    }

    @Test
    void shouldMapSummertSkattegrunnlagWithoutOptionalFields() {

        var source = RsSummertSkattegrunnlag.builder().inntektsaar("2025").build();

        var result = mapper.map(source, SigrunstubSummertskattegrunnlagRequest.Summertskattegrunnlag.class, context);

        assertThat(result.getPersonidentifikator()).isEqualTo(IDENT);
        assertThat(result.getInntektsaar()).isEqualTo("2025");
        assertThat(result.getAjourholdstidspunkt()).isNull();
        assertThat(result.getSkatteoppgjoersdato()).isNull();
        assertThat(result.getSkjermet()).isNull();
        assertThat(result.getStadie()).isNull();
        assertThat(result.getGrunnlag()).isEmpty();
        assertThat(result.getKildeskattPaaLoennGrunnlag()).isEmpty();
        assertThat(result.getSvalbardGrunnlag()).isEmpty();
    }

    private static RsSummertSkattegrunnlag.Grunnlag grunnlag(
            String kategori, String tekniskNavn, int beloep, Spesifisering... spesifiseringer) {

        return RsSummertSkattegrunnlag.Grunnlag.builder()
                .andelOverfoertFraBarn(25)
                .beloep(beloep)
                .kategori(kategori)
                .tekniskNavn(tekniskNavn)
                .spesifisering(List.of(spesifiseringer))
                .build();
    }

    private static Stream<Arguments> testdataEiere() {

        return Stream.of(
                Arguments.of(null, "Dolly"),
                Arguments.of("", "Dolly"),
                Arguments.of(" ", "Dolly"),
                Arguments.of("AnnenEier", "AnnenEier"),
                Arguments.of(" AnnenEier ", " AnnenEier "));
    }

    private static Stream<Arguments> spesifiseringstyper() {

        return Arrays.stream(Spesifisering.class.getAnnotation(JsonSubTypes.class).value())
                .map(type -> Arguments.of(type.name(), type.value()));
    }
}
