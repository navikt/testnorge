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
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.RsBruker;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequestMapping("/api/v1/bruker")
@RequiredArgsConstructor
public class BrukerController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @GetMapping("/current")
    @Operation(description = "Hent pålogget Bruker")
    @ApiResponse(responseCode = "200", description = "Pålogget bruker. Testgrupper er ikke inkludert.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsBruker.class)))
    public Mono<RsBruker> getCurrentBruker() {

        return dollyBackendConsumer.getCurrentBruker()
                .map(bruker -> {
                    bruker.setGrupper(null);
                    return bruker;
                });
    }
}
