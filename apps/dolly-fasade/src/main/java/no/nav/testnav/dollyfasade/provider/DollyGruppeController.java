package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@UserLogger
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "api/v1/gruppe")
public class DollyGruppeController {

    private final DollyBackendConsumer dollyBackendConsumer;

    @PostMapping
    @Operation(description = "Opprett testgruppe")
    public Mono<RsTestgruppe> opprettTestgruppe(@RequestBody RsOpprettEndreTestgruppe createTestgruppeRequest) {

        return dollyBackendConsumer.opprettTestgruppe(createTestgruppeRequest);
    }

    @PutMapping(value = "/{gruppeId}")
    @Operation(description = "Oppdater testgruppe")
    public Mono<RsTestgruppe> oppdaterTestgruppe(@PathVariable("gruppeId") Long gruppeId,
                                                 @RequestBody RsOpprettEndreTestgruppe testgruppe) {

        return dollyBackendConsumer.oppdaterTestgruppe(gruppeId, testgruppe);
    }

    @GetMapping
    @Operation(description = "Hent testgrupper for bruker eller alle")
    public Mono<RsTestgruppePage> getTestgrupper(@RequestParam(value = "pageNo", defaultValue = "0") Integer pageNo,
                                                 @RequestParam(value = "pageSize", defaultValue = "10000") Integer pageSize,
                                                 @RequestParam(value = "brukerId", required = false) String brukerId) {

        return dollyBackendConsumer.getAllTestgrupper(pageNo, pageSize, brukerId);
    }

    @GetMapping("/{gruppeId}/page/{pageNo}")
    @Operation(description = "Hent testgruppe med innhold")
    public Mono<RsTestgruppeMedBestillingId> getPaginertTestgruppe(@PathVariable("gruppeId") Long gruppeId,
                                                                   @PathVariable("pageNo") Integer pageNo,
                                                                   @RequestParam Integer pageSize,
                                                                   @RequestParam(required = false) String sortKolonne,
                                                                   @RequestParam(required = false) String sortRetning) {

        return dollyBackendConsumer.getPaginertTestgruppe(gruppeId, pageNo, pageSize, sortKolonne, sortRetning);
    }

    @DeleteMapping("/{gruppeId}")
    @Operation(description = "Slett gruppe")
    public Mono<Void> slettgruppe(@PathVariable("gruppeId") Long gruppeId) {

        return dollyBackendConsumer.deleteTestgruppe(gruppeId);
    }
}