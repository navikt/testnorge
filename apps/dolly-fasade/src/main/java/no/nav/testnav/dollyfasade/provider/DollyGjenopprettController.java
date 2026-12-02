package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/dolly/gjenopprett")
public class DollyGjenopprettController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @PutMapping("/gruppe/{gruppeId}")
    @Operation(description = "Gjenopprett alle personer tilhørende en gruppe")
    public Mono<RsBestillingStatus> gjenopprettGruppe(@PathVariable("gruppeId") Long gruppeId,
                                                      @Parameter(description = "Liste med miljoer; " +
                                                                               "når utelatt hentes miljøvalg fra tilhørende tildligere bestillinger.")
                                                      @RequestParam(value = "miljoer", required = false) List<String> miljoer) {

        return dollyBackendConsumer.gjenopprettGruppe(gruppeId, miljoer);
    }

    @Operation(description = "Gjenopprett person: gjenoppretter alle bestillinger tilhørende personen")
    @PutMapping("/ident/{ident}")
    public Mono<RsBestillingStatus> gjenopprettPersone(@PathVariable String ident,
                                                       @Parameter(description = "Liste med miljoer; " +
                                                                                "når utelatt hentes miljøvalg fra tilhørende tildligere bestillinger.")
                                                       @RequestParam(required = false) List<String> miljoer) {

        return dollyBackendConsumer.gjenopprettPerson(ident, miljoer);
    }

    @PutMapping("/bestilling/{bestillingId}")
    @Operation(description = "Gjenopprett en bestilling")
    public Mono<RsBestillingStatus> gjenopprettBestilling(@PathVariable("bestillingId") Long bestillingId,
                                                          @Parameter(description = "Liste med miljoer; " +
                                                                                   "når utelatt hentes miljøvalg fra opprinnelig bestilling.")
                                                          @RequestParam(value = "miljoer", required = false) List<String> miljoer) {

        return dollyBackendConsumer.gjenopprettBestilling(bestillingId, miljoer);
    }
}
