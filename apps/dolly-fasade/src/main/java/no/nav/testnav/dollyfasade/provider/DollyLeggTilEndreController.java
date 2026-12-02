package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingLeggTilPaaGruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUpdateRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/dolly/leggtilendre")
public class DollyLeggTilEndreController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @PutMapping("/{gruppeId}/leggtilpaagruppe")
    @Operation(description = "Legg til/ endre opplysninger på alle personer i gruppe")
    public Mono<RsBestillingStatus> leggTilPaaGruppe(@PathVariable("gruppeId") Long gruppeId,
                                                     @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Nye personer kan ikke opprettes fra dette endepunkt, dvs. "opprettNyPerson" blir ignorert.
                                                           Noen opplysningstyper krever at miljøer (environments [q1,q2 og/eller q4]) er satt, slike som
                                                           aareg, arenaforvalter, dokarkiv, pensjonsforvalter, inntektsmelding, instdata, instdataKdi.
                                                           """)
                                                     @RequestBody RsDollyBestillingLeggTilPaaGruppe request) {

        return dollyBackendConsumer.leggTilPaaGruppe(gruppeId, request);
    }

    @PutMapping("/ident/{ident}")
    @Operation(description = "Legg til/ endre opplysninger på person")

    public Mono<RsBestillingStatus> leggTilPaaPerson(@PathVariable String ident,
                                                     @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Ny person kan ikke opprettes fra dette endepunkt, dvs. "opprettNyPerson" blir ignorert.
                                                           Noen opplysningstyper krever at miljøer (environments [q1,q2 og/eller q4]) er satt, slike som
                                                           aareg, arenaforvalter, dokarkiv, pensjonsforvalter, inntektsmelding, instdata, instdataKdi.
                                                           """)
                                                     @RequestBody RsDollyUpdateRequest request) {

        return dollyBackendConsumer.leggTilPaaPerson(ident, request);
    }
}
