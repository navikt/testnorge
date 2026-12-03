package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

import static no.nav.testnav.dollyfasade.utility.TextUtility.ASYK_BESKRIVELSE;
import static no.nav.testnav.dollyfasade.utility.TextUtility.BESTILLING_STATUS;
import static no.nav.testnav.dollyfasade.utility.TextUtility.MILJOE_OPPLYSNINGER;

@UserLogger
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/dolly/gjenopprett")
public class DollyGjenopprettController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @PutMapping("/gruppe/{gruppeId}")
    @Operation(description = """
                             Gjenopprett alle personer tilhørende en gruppe.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> gjenopprettGruppe(@PathVariable("gruppeId") Long gruppeId,
                                                      @Parameter(description = MILJOE_OPPLYSNINGER)
                                                      @RequestParam(value = "miljoer", required = false) List<String> miljoer) {

        return dollyBackendConsumer.gjenopprettGruppe(gruppeId, miljoer)
                .map(RsBestillingStatus::getId);
    }

    @PutMapping("/ident/{ident}")
    @Operation(description = """
                             Gjenopprett person: gjenoppretter alle bestillinger tilhørende personen.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> gjenopprettPersone(@PathVariable String ident,
                                                       @Parameter(description = MILJOE_OPPLYSNINGER)
                                                       @RequestParam(required = false) List<String> miljoer) {

        return dollyBackendConsumer.gjenopprettPerson(ident, miljoer)
                .map(RsBestillingStatus::getId);
    }

    @PutMapping("/bestilling/{bestillingId}")
    @Operation(description = """
                             Gjenopprett en bestilling.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> gjenopprettBestilling(@PathVariable("bestillingId") Long bestillingId,
                                                          @Parameter(description = MILJOE_OPPLYSNINGER)
                                                          @RequestParam(value = "miljoer", required = false) List<String> miljoer) {

        return dollyBackendConsumer.gjenopprettBestilling(bestillingId, miljoer)
                .map(RsBestillingStatus::getId);
    }
}
