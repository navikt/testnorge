package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.dollyfasade.service.DollyBestillingService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import static no.nav.testnav.dollyfasade.utility.TextUtility.ANDRE_OPPLYSNINGSTYPER;
import static no.nav.testnav.dollyfasade.utility.TextUtility.ASYK_BESKRIVELSE;
import static no.nav.testnav.dollyfasade.utility.TextUtility.BESTILLING_STATUS;

@UserLogger
@ApiErrorResponses
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/dolly/bestilling", produces = MediaType.APPLICATION_JSON_VALUE)
public class DollyBestillingController {

    private final DollyBestillingService dollyBestillingService;
    private final DollyBackendConsumer dollyBackendConsumer;

    @PostMapping("/gruppe/{gruppeId}")
    @ApiBadRequestResponse
    @ApiResponse(responseCode = "200", description = BESTILLING_STATUS,
            content = @Content(mediaType = "application/json", schema = @Schema(type = "integer", format = "int64")))
    @ApiResponse(responseCode = "404", description = "Testgruppen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @Operation(description = """
                             Opprett berikede syntetiske testpersoner, maks antall 5 basert på fødselsdato, kjønn og identtype etc.
                             """ + ASYK_BESKRIVELSE)
    public Mono<Long> opprettIdentBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                           @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Ingen personopplysninger er nødvendig for å lage en fullverdig syntetisk testperson i alder 30-60 år.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                           @RequestBody RsDollyBestillingRequest request) {

        return dollyBestillingService.bestillingFraKriterier(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @PostMapping("/gruppe/{gruppeId}/fraidenter")
    @Operation(description = """
                             Opprett berikede testpersoner basert på eskisterende identer, maksimum 5.
                             
                             Identer som velges må validere mot `POST /api/v1/ident/eksistens`.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(responseCode = "200", description = BESTILLING_STATUS,
            content = @Content(mediaType = "application/json", schema = @Schema(type = "integer", format = "int64")))
    @ApiResponse(responseCode = "400", description = "Ingen identer er angitt, ingen er tilgjengelige for oppretting, eller forespørselen er ugyldig.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(name = "Ingen tilgjengelige identer", value = """
                            {
                              "type": "about:blank",
                              "title": "Bad Request",
                              "status": 400,
                              "detail": "Ingen av identene er tilgjengelig for oppretting"
                            }
                            """)))
    @ApiResponse(responseCode = "404", description = "Testgruppen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<Long> opprettIdentBestillingFraIdenter(@PathVariable("gruppeId") Long gruppeId,
                                                       @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Personer får ident fra "opprettFraIdenter" i requesten; øvrige egenskaper legges automatisk til og behøver ikke
                                                           angis for å få fullverdige testpersoner.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                       @RequestBody RsDollyBestillingFraIdenterRequest request) {

        return dollyBestillingService.bestillingFraIdenter(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @PostMapping("/gruppe/{gruppeId}/importfrapdl")
    @Operation(description = """
                             Importer testpersoner fra Tenor/Skatteetaten, maksimum 5, og legg til beriking for andre opplysningstyper.
                             
                             Kandidater for import kan hentes vha `GET /api/v1/dolly/tenor/personer/oversikt` evt.
                             `GET /api/v1/dolly/tenor/personer`
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(responseCode = "200", description = BESTILLING_STATUS,
            content = @Content(mediaType = "application/json", schema = @Schema(type = "integer", format = "int64")))
    @ApiResponse(responseCode = "400", description = "Ingen identer er angitt, ingen er tilgjengelige for import, eller forespørselen er ugyldig.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(name = "Ingen identer angitt", value = """
                            {
                              "type": "about:blank",
                              "title": "Bad Request",
                              "status": 400,
                              "detail": "Ingen identer er angitt for bestilling"
                            }
                            """)))
    @ApiResponse(responseCode = "404", description = "Testgruppen eller en oppgitt ressurs ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<Long> importAvIdenterFraPdlBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                                    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Benytter fullverdige testpersoner fra Skatt, som angitt av "identer" i requesten.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                                    @RequestBody RsDollyImportFraPdlRequest request) {

        return dollyBestillingService.importFraPdlBestilling(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @GetMapping("/{bestillingId}")
    @ApiBadRequestResponse
    @Operation(description = "Hent bestillingstatus og fremdrift for bestilling med angitt id")
    @ApiResponse(responseCode = "200", description = "Bestillingsstatus og fremdrift.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsBestillingStatus.class)))
    @ApiResponse(responseCode = "404", description = "Bestillingen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<RsBestillingStatus> getBestillingById(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.getBestillingStatus(bestillingId);
    }

    @DeleteMapping("/{bestillingId}")
    @ApiBadRequestResponse
    @Operation(description = "Slett bestilling for id")
    @ApiResponse(responseCode = "200", description = "Bestillingen er slettet. Ingen body.", content = @Content)
    @ApiResponse(responseCode = "404", description = "Bestillingen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<Void> deleteBestillingById(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.deleteBestilling(bestillingId);
    }

    @PutMapping("/{bestillingId}/stop")
    @Operation(description = "Stopp en Bestilling med bestillingsId")
    @ApiResponse(responseCode = "200", description = "Bestillingen er stoppet. Ingen body.", content = @Content)
    @ApiResponse(responseCode = "400", description = "Bestillingen er allerede ferdigstilt, eller forespørselen er ugyldig.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Bestillingen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<Void> stopBestillingProgress(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.stopBestilling(bestillingId);
    }
}
