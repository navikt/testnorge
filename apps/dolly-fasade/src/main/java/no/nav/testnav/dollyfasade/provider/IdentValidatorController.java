package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.IdentpoolConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.dollyfasade.service.IdentEksistensService;
import no.nav.testnav.libs.dto.identpool.v2.ValideringResponseDTO;
import no.nav.testnav.libs.dto.pdlforvalter.v1.AvailibilityResponseDTO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/ident")
public class IdentValidatorController {

    private final IdentpoolConsumer identpoolConsumer;
    private final IdentEksistensService identEksistensService;

    @PostMapping("/validerflere")
    @Operation(description = "Validering for nye og gamle test-identer")
    @ApiResponse(responseCode = "200", description = "Liste med valideringsresultat per ident. Ugyldige identer beskrives i resultatet, ikke som HTTP-feil.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = ValideringResponseDTO.class))))
    public Flux<ValideringResponseDTO> validerflere(@RequestBody List<String> request) {

        return identpoolConsumer.validerflere(request);
    }

    @PostMapping(value = "/eksistens")
    @Operation(description = "Sjekk om ident(er) er gyldig(e) og tilgjengelig(e) for oppretting av ny(e) person(er)")
    @ApiResponse(responseCode = "200", description = "Liste med tilgjengelighet og status per ident. Prodlike identer markeres som utilgjengelige.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AvailibilityResponseDTO.class))))
    public Flux<AvailibilityResponseDTO> getIdentAvailability(@Parameter(description = "Ident(er) som skal sjekkes")
                                                              @RequestBody List<String> identer) {

        return identEksistensService.getAvailSyntetisk(identer);
    }
}