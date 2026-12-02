package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/dolly/bestilling", produces = MediaType.APPLICATION_JSON_VALUE)
public class DollyBestillingController {

    private final DollyBestillingService dollyBestillingService;
    private final DollyBackendConsumer dollyBackendConsumer;

    @PostMapping("/{gruppeId}/bestilling")
    @Operation(description = "Opprett berikede syntetiske testpersoner, maks antall 5 basert på fødselsdato, kjønn og identtype etc")
    public Mono<RsBestillingStatus> opprettIdentBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                           @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Ingen personopplysninger er nødvendig for å lage en fullverdig syntetisk testperson i alder 30-60 år.
                                                           Noen opplysningstyper krever at miljøer (environments [q1,q2 og/eller q4]) er satt, slike som
                                                           aareg, arenaforvalter, dokarkiv, pensjonsforvalter, inntektsmelding, instdata, instdataKdi.
                                                           """)
                                                           @RequestBody RsDollyBestillingRequest request) {

        return dollyBestillingService.bestillingFraKriterier(gruppeId, request);
    }

    @Operation(description = "Opprett berikede testpersoner basert på eskisterende identer, maksimum 5")
    @PostMapping("/{gruppeId}/bestilling/fraidenter")
    public Mono<RsBestillingStatus> opprettIdentBestillingFraIdenter(@PathVariable("gruppeId") Long gruppeId,
                                                                     @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Personer får ident fra "opprettFraIdenter" i requesten; øvrige egenskaper legges automatisk til og behver ikke
                                                           angis for å få fullverdige testpersoner.
                                                           Noen opplysningstyper krever at miljøer (environments [q1,q2 og/eller q4]) er satt, slike som
                                                           aareg, arenaforvalter, dokarkiv, pensjonsforvalter, inntektsmelding, instdata, instdataKdi.
                                                           """)
                                                                     @RequestBody RsDollyBestillingFraIdenterRequest request) {

        return dollyBestillingService.bestillingFraIdenter(gruppeId, request);
    }

    @Operation(description = "Importer testpersoner fra Tenor/Skattetaten, maksimum 5, og legg til beriking for andre opplysningstyper")
    @PostMapping("/{gruppeId}/bestilling/importfrapdl")
    public Mono<RsBestillingStatus> importAvIdenterFraPdlBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                                    @io.swagger.v3.oas.annotations.parameters.RequestBody(description = """
                                                           Benytter fullverdige testpersoner fra Skatt, som angitt av "identer" i requesten.
                                                           Noen opplysningstyper krever at miljøer (environments [q1,q2 og/eller q4]) er satt, slike som
                                                           aareg, arenaforvalter, dokarkiv, pensjonsforvalter, inntektsmelding, instdata, instdataKdi.
                                                           """)
                                                                    @RequestBody RsDollyImportFraPdlRequest request) {

        return dollyBestillingService.importFraPdlBestilling(gruppeId, request);
    }

    @GetMapping("/{bestillingId}")
    @Operation(description = "Hent bestilling for bestillingsId og vis status på fremdrift")
    public Mono<RsBestillingStatus> getBestillingById(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.getBestillingStatus(bestillingId);
    }

    @DeleteMapping("/{bestillingId}")
    @Operation(description = "Slett Bestilling med bestillingsId")
    public Mono<Void> deleteBestillingById(@PathVariable("bestillingId") Long bestillingId) {

        return dollyBackendConsumer.deleteBestilling(bestillingId);
    }
}
