package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.consumer.PdlPersonConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.libs.dto.personservice.v1.PdlMiljoer;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.util.List;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequestMapping("/api/v1/person")
@RequiredArgsConstructor
public class PersonController {

    private final DollyBackendConsumer dollyBackendConsumer;
    private final PdlPersonConsumer pdlPersonConsumer;

    @GetMapping("/ident/{ident}")
    @Operation(description = "Henter PDL-person angitt ved ident og miljø, Q2 eller Q1")
    @ApiResponse(responseCode = "200", description = "JSON-respons fra PDL for valgt ident og miljø.",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(type = "object", additionalProperties = Schema.AdditionalPropertiesValue.TRUE)))
    public Mono<JsonNode> getPdlPersonMiljoe(@PathVariable("ident") String ident,
                              @RequestParam(value = "pdlMiljoe", required = false, defaultValue = "Q2") PdlMiljoer
                                      pdlMiljoe) {
        return pdlPersonConsumer.getPdlPerson(ident, pdlMiljoe);
    }

    @GetMapping("/identer")
    @Operation(description = "Henter flere PDL-personer i hht liste av identer, fra PDL i Q2")
    @ApiResponse(responseCode = "200", description = "JSON-respons fra PDL med resultatene for de forespurte identene.",
            content = @Content(mediaType = "application/json",
                    schema = @Schema(type = "object", additionalProperties = Schema.AdditionalPropertiesValue.TRUE)))
    public Mono<JsonNode> getPdlPersoner(@RequestParam("identer") List<String> identer) {

        return pdlPersonConsumer.getPdlPersoner(identer);
    }

    @Operation(description = "Slett person med tilhørende bestillinger og data i Dolly")
    @DeleteMapping("/ident/{ident}")
    @ApiResponse(responseCode = "200", description = "Personen med tilhørende bestillinger og data er slettet fra Dolly. Ingen body.", content = @Content)
    @ApiResponse(responseCode = "404", description = "Testpersonen ble ikke funnet.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<Void> deletePerson(@PathVariable String ident) {

        return dollyBackendConsumer.deletePerson(ident);
    }
}
