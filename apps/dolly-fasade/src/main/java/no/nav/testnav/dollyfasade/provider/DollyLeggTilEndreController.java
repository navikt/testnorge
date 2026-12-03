package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingLeggTilPaaGruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUpdateRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import static no.nav.testnav.dollyfasade.utility.TextUtility.ANDRE_OPPLYSNINGSTYPER;
import static no.nav.testnav.dollyfasade.utility.TextUtility.ASYK_BESKRIVELSE;
import static no.nav.testnav.dollyfasade.utility.TextUtility.BESTILLING_STATUS;

@UserLogger
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/dolly/leggtilendre")
public class DollyLeggTilEndreController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @PutMapping("/gruppe/{gruppeId}")
    @Operation(description = """
                             Legg til/ endre opplysninger på alle personer i gruppe.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> leggTilPaaGruppe(@PathVariable("gruppeId") Long gruppeId,
                                                     @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Nye personer kan ikke opprettes fra dette endepunkt, dvs. "opprettNyPerson" blir ignorert.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                     @RequestBody RsDollyBestillingLeggTilPaaGruppe request) {

        return dollyBackendConsumer.leggTilPaaGruppe(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @PutMapping("/ident/{ident}")
    @Operation(description = """
                             Legg til/ endre opplysninger på person.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> leggTilPaaPerson(@PathVariable String ident,
                                                     @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Ny person kan ikke opprettes fra dette endepunkt, dvs. "opprettNyPerson" blir ignorert.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                     @RequestBody RsDollyUpdateRequest request) {

        return dollyBackendConsumer.leggTilPaaPerson(ident, request)
                .map(RsBestillingStatus::getId);
    }
}
