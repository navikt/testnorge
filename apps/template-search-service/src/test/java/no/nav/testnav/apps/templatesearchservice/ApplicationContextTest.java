package no.nav.testnav.apps.templatesearchservice;

import no.nav.dolly.libs.test.DollyApplicationContextTest;
import no.nav.dolly.libs.test.DollySpringBootTest;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.repository.SoekMalRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.convert.ConversionService;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DollySpringBootTest
class ApplicationContextTest extends DollyApplicationContextTest {

    @Autowired
    private SoekMalRepository malRepository;

    @Autowired
    @Qualifier("webFluxConversionService")
    private ConversionService webFluxConversionService;

    @Test
    void shouldConvertSoekTypePathVariableCaseInsensitively() {
        assertThat(webFluxConversionService.convert("dolly", SoekType.class)).isEqualTo(SoekType.DOLLY);
        assertThat(webFluxConversionService.convert("tenor", SoekType.class)).isEqualTo(SoekType.TENOR);
    }

    @Test
    void shouldQueryH2TableUsingSpringDataIdentifiers() {
        var now = Instant.now();
        var mal = SoekMal.builder()
                .malNavn("Min mal")
                .soekType(SoekType.TENOR)
                .soekKriterier("{}")
                .brukerId("azure-id")
                .brukernavn("Testbruker")
                .brukertype(SoekMalBrukerType.AZURE)
                .opprettet(now)
                .sistOppdatert(now)
                .build();

        StepVerifier.create(malRepository.deleteAll()
                        .then(malRepository.save(mal))
                        .then(malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase(
                                "azure-id",
                                SoekType.TENOR,
                                "MIN MAL")))
                .assertNext(savedMal -> assertThat(savedMal.getMalNavn()).isEqualTo("Min mal"))
                .verifyComplete();
    }

    @Test
    void shouldExposeTenorAndDollySoekRequestSchemasForTemplateCriteria() {
        webTestClient.get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("""
                        $.components.schemas.OpprettSoekMalRequest.properties.soekKriterier.anyOf[*]['$ref']
                        """)
                .isEqualTo(List.of("#/components/schemas/TenorRequest", "#/components/schemas/DollySoekRequest"))
                .jsonPath("""
                        $.components.schemas.SoekMalResponse.properties.soekKriterier.anyOf[*]['$ref']
                        """)
                .isEqualTo(List.of("#/components/schemas/TenorRequest", "#/components/schemas/DollySoekRequest"))
                .jsonPath("$.components.schemas.TenorRequest.properties.arbeidsforhold")
                .exists()
                .jsonPath("$.components.schemas.TenorRequest.properties.beregnetSkatt")
                .exists()
                .jsonPath("$.components.schemas.TenorRequest.properties.tjenestepensjonsavtale")
                .exists()
                .jsonPath("$.components.schemas.TenorRequest.properties.roller.items.enum")
                .isArray()
                .jsonPath("$.components.schemas.DollySoekRequest.properties.personRequest")
                .exists();
    }
}
