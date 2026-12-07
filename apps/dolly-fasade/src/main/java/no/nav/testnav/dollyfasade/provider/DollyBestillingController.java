package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.service.DollyBestillingService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
@RequestMapping(value = "/api/v1/dolly/bestilling", produces = MediaType.APPLICATION_JSON_VALUE)
public class DollyBestillingController {

    private final DollyBestillingService dollyBestillingService;
    private final DollyBackendConsumer dollyBackendConsumer;

    @PostMapping("/gruppe/{gruppeId}")
    @ApiResponse(description = BESTILLING_STATUS)
    @Operation(description = """
                             Opprett berikede syntetiske testpersoner, maks antall 5 basert på fødselsdato, kjønn og identtype etc.
                             """ + ASYK_BESKRIVELSE)
    public Mono<Long> opprettIdentBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                           @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Ingen personopplysninger er nødvendig for å lage en fullverdig syntetisk testperson i alder 30-60 år.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                           @RequestBody RsDollyBestillingRequest request) {

        return dollyBestillingService.bestillingFraKriterier(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @PostMapping("/gruppe/{gruppeId}/fraidenter")
    @Operation(description = """
                             Opprett berikede testpersoner basert på eskisterende identer, maksimum 5.
                             
                             Identer som velges må validere mot `POST /api/v1/ident/eksistens`.
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> opprettIdentBestillingFraIdenter(@PathVariable("gruppeId") Long gruppeId,
                                                       @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Personer får ident fra "opprettFraIdenter" i requesten; øvrige egenskaper legges automatisk til og behøver ikke
                                                           angis for å få fullverdige testpersoner.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                       @RequestBody RsDollyBestillingFraIdenterRequest request) {

        return dollyBestillingService.bestillingFraIdenter(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @PostMapping("/gruppe/{gruppeId}/importfrapdl")
    @Operation(description = """
                             Importer testpersoner fra Tenor/Skatteetaten, maksimum 5, og legg til beriking for andre opplysningstyper.
                             
                             Kandidater for import kan hentes vha `GET /api/v1/dolly/tenor/personer/oversikt` evt.
                             `GET /api/v1/dolly/tenor/personer`
                             """ + ASYK_BESKRIVELSE)
    @ApiResponse(description = BESTILLING_STATUS)
    public Mono<Long> importAvIdenterFraPdlBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                                    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Benytter fullverdige testpersoner fra Skatt, som angitt av "identer" i requesten.
                                                           """ + ANDRE_OPPLYSNINGSTYPER)
                                                                    @RequestBody RsDollyImportFraPdlRequest request) {

        return dollyBestillingService.importFraPdlBestilling(gruppeId, request)
                .map(RsBestillingStatus::getId);
    }

    @GetMapping("/{bestillingId}")
    @Operation(description = "Hent bestillingstatus og fremdrift for bestilling med angitt id")
    public Mono<RsBestillingStatus> getBestillingById(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.getBestillingStatus(bestillingId);
    }

    @DeleteMapping("/{bestillingId}")
    @Operation(description = "Slett bestilling for id")
    public Mono<Void> deleteBestillingById(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.deleteBestilling(bestillingId);
    }

    @PutMapping("/{bestillingId}/stop")
    @Operation(description = "Stopp en Bestilling med bestillingsId")
    public Mono<Void> stopBestillingProgress(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.stopBestilling(bestillingId);
    }
}
