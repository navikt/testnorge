package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestillingSimple;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@UserLogger
@RequestMapping("/api/v1/bestilling/maler")
@RestController
@RequiredArgsConstructor
public class DollyBestillingMalController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @GetMapping("/brukerId/{brukerId}")
    @Operation(description = "Hent mal-bestilling, for angitt brukerId, evt ALLE eller FELLES (for anonyme maler)")
    public Flux<RsMalBestilling> getMalBestillingerBrukerId(@PathVariable("brukerId") String brukerId) {

        return dollyBackendConsumer.getMalBestillingerBrukerId(brukerId);
    }

    @GetMapping("/oversikt")
    @Operation(description = "Hent oversikt maler")
    public Mono<RsMalBestillingSimple> getMalBestillinger() {

        return dollyBackendConsumer.getMalBestillingOversikt();
    }
}