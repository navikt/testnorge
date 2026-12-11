package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestillingSimple;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RequestMapping("/api/v1/bestilling/maler")
@RestController
@RequiredArgsConstructor
public class DollyBestillingMalController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @GetMapping("/brukerId/{brukerId}")
    @Operation(description = "Hent mal-bestilling, for angitt brukerId, evt ALLE eller FELLES (for anonyme maler)")
    @ApiResponse(responseCode = "200", description = "Liste over bestillingsmaler for valgt bruker, ALLE eller FELLES.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = RsMalBestilling.class))))
    public Flux<RsMalBestilling> getMalBestillingerBrukerId(@PathVariable("brukerId") String brukerId) {

        return dollyBackendConsumer.getMalBestillingerBrukerId(brukerId);
    }

    @GetMapping("/oversikt")
    @Operation(description = "Hent oversikt maler")
    @ApiResponse(responseCode = "200", description = "Oversikt over bestillingsmaler.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsMalBestillingSimple.class)))
    public Mono<RsMalBestillingSimple> getMalBestillinger() {

        return dollyBackendConsumer.getMalBestillingOversikt();
    }
}