package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/gruppe")
public class DollyGruppeController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @PostMapping
    @Operation(description = "Opprett testgruppe")
    @ApiResponse(responseCode = "200", description = "Den opprettede testgruppen.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsTestgruppe.class)))
    public Mono<RsTestgruppe> opprettTestgruppe(@RequestBody RsOpprettEndreTestgruppe createTestgruppeRequest) {

        return dollyBackendConsumer.opprettTestgruppe(createTestgruppeRequest);
    }

    @PutMapping(value = "/{gruppeId}")
    @Operation(description = "Oppdater testgruppe")
    @ApiResponse(responseCode = "200", description = "Den oppdaterte testgruppen.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsTestgruppe.class)))
    @ApiResponse(responseCode = "404", description = "Testgruppen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<RsTestgruppe> oppdaterTestgruppe(@PathVariable("gruppeId") Long gruppeId,
                                                 @RequestBody RsOpprettEndreTestgruppe testgruppe) {

        return dollyBackendConsumer.oppdaterTestgruppe(gruppeId, testgruppe);
    }

    @GetMapping
    @Operation(description = "Hent testgrupper for bruker eller alle")
    @ApiResponse(responseCode = "200", description = "Paginert oversikt over testgrupper.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsTestgruppePage.class)))
    public Mono<RsTestgruppePage> getTestgrupper(@RequestParam(value = "pageNo", defaultValue = "0") Integer pageNo,
                                                 @RequestParam(value = "pageSize", defaultValue = "10000") Integer pageSize,
                                                 @RequestParam(value = "brukerId", required = false) String brukerId) {

        return dollyBackendConsumer.getAllTestgrupper(pageNo, pageSize, brukerId);
    }

    @GetMapping("/{gruppeId}/page/{pageNo}")
    @Operation(description = "Hent testgruppe med innhold")
    @ApiResponse(responseCode = "200", description = "Testgruppen med personer og bestillingsinformasjon for valgt side.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsTestgruppeMedBestillingId.class)))
    @ApiResponse(responseCode = "404", description = "Testgruppen ble ikke funnet eller er ikke tilgjengelig for brukeren.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<RsTestgruppeMedBestillingId> getPaginertTestgruppe(@PathVariable("gruppeId") Long gruppeId,
                                                                   @PathVariable("pageNo") Integer pageNo,
                                                                   @RequestParam Integer pageSize,
                                                                   @RequestParam(required = false) String sortKolonne,
                                                                   @RequestParam(required = false) String sortRetning) {

        return dollyBackendConsumer.getPaginertTestgruppe(gruppeId, pageNo, pageSize, sortKolonne, sortRetning);
    }

    @DeleteMapping("/{gruppeId}")
    @Operation(description = "Slett gruppe")
    @ApiResponse(responseCode = "200", description = "Testgruppen er slettet. Ingen body.", content = @Content)
    @ApiResponse(responseCode = "404", description = "Testgruppen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<Void> slettgruppe(@PathVariable("gruppeId") Long gruppeId) {

        return dollyBackendConsumer.deleteTestgruppe(gruppeId);
    }
}