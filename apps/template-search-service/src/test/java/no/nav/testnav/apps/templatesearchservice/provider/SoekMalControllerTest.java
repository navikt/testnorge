package no.nav.testnav.apps.templatesearchservice.provider;

import no.nav.testnav.apps.templatesearchservice.config.SoekTypeConverter;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalLagreResult;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOversiktResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.service.SoekMalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;
import static org.springframework.http.MediaType.APPLICATION_JSON;

@ExtendWith(MockitoExtension.class)
class SoekMalControllerTest {

    @Mock
    private SoekMalService malService;

    private WebTestClient webTestClient;
    private SoekMalResponse response;

    @BeforeEach
    void setUp() {
        webTestClient = WebTestClient
                .bindToController(new SoekMalController(malService))
                .controllerAdvice(new SoekMalExceptionAdvice())
                .formatters(registry -> registry.addConverter(new SoekTypeConverter()))
                .build();
        var now = Instant.parse("2026-01-01T10:00:00Z");
        response = new SoekMalResponse(
                42L,
                "Min mal",
                JsonMapper.builder().build().readTree("{}"),
                now,
                now);
    }

    @Test
    void shouldReturnCreatedForNewTemplate() {
        when(malService.save(eq(SoekType.TENOR), any()))
                .thenReturn(Mono.just(new SoekMalLagreResult(response, true)));

        webTestClient.post()
                .uri("/api/v1/tenor/maler/personer")
                .contentType(APPLICATION_JSON)
                .bodyValue("""
                        {
                          "malNavn": "Min mal",
                          "soekKriterier": {}
                        }
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location("/api/v1/tenor/maler/personer/42")
                .expectBody()
                .jsonPath("$.id").isEqualTo(42);
    }

    @Test
    void shouldReturnCreatedForNewDollySoekTemplate() {
        when(malService.save(eq(SoekType.DOLLY), any()))
                .thenReturn(Mono.just(new SoekMalLagreResult(response, true)));

        webTestClient.post()
                .uri("/api/v1/dolly/maler/personer")
                .contentType(APPLICATION_JSON)
                .bodyValue("""
                        {"malNavn":"Min mal","soekKriterier":{}}
                        """)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().location("/api/v1/dolly/maler/personer/42");
    }

    @Test
    void shouldReturnBadRequestForUnknownSoekType() {
        webTestClient.get()
                .uri("/api/v1/ukjent/maler/personer/oversikt")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Forespørselen har ugyldig format.");

        verifyNoInteractions(malService);
    }

    @Test
    void shouldReturnOkForUpdatedTemplate() {
        when(malService.save(eq(SoekType.TENOR), any()))
                .thenReturn(Mono.just(new SoekMalLagreResult(response, false)));

        webTestClient.post()
                .uri("/api/v1/tenor/maler/personer")
                .contentType(APPLICATION_JSON)
                .bodyValue("""
                        {
                          "malNavn": "Min mal",
                          "soekKriterier": {}
                        }
                        """)
                .exchange()
                .expectStatus().isOk();
    }

    @Test
    void shouldReturnUsersWithTemplatesOverview() {
        when(malService.getMalOversikt(SoekType.TENOR)).thenReturn(Mono.just(new SoekMalOversiktResponse(
                List.of(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse("azure-id", "Testbruker")))));

        webTestClient.get()
                .uri("/api/v1/tenor/maler/personer/oversikt")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.standardBrukerId").doesNotExist()
                .jsonPath("$.brukereMedMaler[0].brukerId").isEqualTo("ALLE")
                .jsonPath("$.brukereMedMaler[1].brukerId").isEqualTo("azure-id")
                .jsonPath("$.brukereMedMaler[1].maler").doesNotExist();
    }

    @Test
    void shouldReturnTemplatesForSelectedUser() {
        when(malService.getMaler(SoekType.TENOR, "azure-id")).thenReturn(Flux.just(response));

        webTestClient.get()
                .uri("/api/v1/tenor/maler/personer/brukerId/azure-id")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].id").isEqualTo(42)
                .jsonPath("$[0].malNavn").isEqualTo("Min mal");
    }

    @Test
    void shouldReturnNoContentWhenTemplateIsDeleted() {
        when(malService.delete(SoekType.TENOR, 42L)).thenReturn(Mono.empty());

        webTestClient.delete()
                .uri("/api/v1/tenor/maler/personer/42")
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void shouldReturnExceptionInformationWithoutSensitiveContext() {
        when(malService.delete(SoekType.TENOR, 42L))
                .thenReturn(Mono.error(new ResponseStatusException(NOT_FOUND, "Malen ble ikke funnet.")));

        webTestClient.delete()
                .uri("/api/v1/tenor/maler/personer/42")
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.error").isEqualTo("Not Found")
                .jsonPath("$.message").isEqualTo("Malen ble ikke funnet.")
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.path").isEqualTo("/api/v1/tenor/maler/personer/42");
    }

    @Test
    void shouldReturnServiceUnavailableWhenTeamCannotBeResolved() {
        when(malService.save(eq(SoekType.TENOR), any()))
                .thenReturn(Mono.error(new ResponseStatusException(
                        SERVICE_UNAVAILABLE,
                        "Aktivt team kunne ikke hentes. Prøv igjen senere.",
                        new IllegalStateException("Intern årsak."))));

        webTestClient.post()
                .uri("/api/v1/tenor/maler/personer")
                .contentType(APPLICATION_JSON)
                .bodyValue("""
                        {"malNavn":"Min mal","soekKriterier":{}}
                        """)
                .exchange()
                .expectStatus().isEqualTo(503)
                .expectBody()
                .jsonPath("$.message").isEqualTo("Aktivt team kunne ikke hentes. Prøv igjen senere.")
                .jsonPath("$.status").isEqualTo(503);
    }

}
