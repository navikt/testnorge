package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.IdentpoolConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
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
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v2/ident")
public class IdentValidatorController {

    private final IdentpoolConsumer identpoolConsumer;
    private final IdentEksistensService identEksistensService;

    @PostMapping("/validerflere")
    @Operation(description = "Validering for nye og gamle test-identer")
    public Flux<ValideringResponseDTO> validerflere(@Valid @RequestBody List<String> request) {

        return identpoolConsumer.validerflere(request);
    }

    @PostMapping(value = "/eksistens")
    @Operation(description = "Sjekk om ident(er) er gyldig(e) og tilgjengelig(e) for oppretting av ny(e) person(er)")
    public Flux<AvailibilityResponseDTO> getIdentAvailability(@Parameter(description = "Ident(er) som skal sjekkes")
                                                              @RequestBody List<String> identer) {

        return identEksistensService.getAvailSyntetisk(identer);
    }
}