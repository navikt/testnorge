package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.consumer.DollySearchConsumer;
import no.nav.testnav.dollyfasade.consumer.PdlForvalterConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.BestillingFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.GruppeFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.navigering.RsWhereAmI;
import no.nav.testnav.libs.dto.dollysearchservice.v1.IdentdataDTO;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequestMapping("/api/v1/naviger")
@RequiredArgsConstructor
public class DollyNavigasjonController {

    private final DollyBackendConsumer dollyBackendConsumer;
    private final PdlForvalterConsumer pdlForvalterConsumer;
    private final DollySearchConsumer dollySearchConsumer;

    @Operation(description = """
            Naviger til ønsket testperson; returner gruppe og sidetall for personen.
            
            Sidetall antar 0 som første side, og sidestørrelse kan endres med request parameter 'pageSize'.
            """)
    @GetMapping("/ident/{ident}")
    @ApiResponse(responseCode = "200", description = "Testpersonens gruppe og sidenummer.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = RsWhereAmI.class)))
    @ApiResponse(responseCode = "404", description = "Testpersonen ble ikke funnet i Dolly.",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    public Mono<RsWhereAmI> navigerTilTestident(@PathVariable String ident,
                                                @RequestParam(defaultValue = "10") int pageSize) {

        return dollyBackendConsumer.navigerTilIdent(ident, pageSize);
    }

    @GetMapping("/dollyperson/fragment")
    @Operation(description = "Søk etter identitet i Dolly database basert på fragment av ident og/eller en eller flere navn")
    @ApiResponse(responseCode = "200", description = "Liste over identer og navn som matcher søket. Listen er tom hvis søket ikke gir treff.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = IdentdataDTO.class))))
    public Flux<IdentdataDTO> getDollyPersonFragment(@Parameter(description = "Fragment av ident og/eller en eller flere navn")
                                                     @RequestParam String fragment,
                                                     @Parameter(description = "Sidenummer ved sortering på 'sistOppdatert' og nyeste først")
                                                     @RequestParam(required = false, defaultValue = "0") Integer sidenummer,
                                                     @Parameter(description = "Sidestørrelse ved sortering på 'sistOppdatert' og nyeste først")
                                                     @RequestParam(required = false, defaultValue = "10") Integer sidestorrelse) {

        return pdlForvalterConsumer.getPersonFragment(fragment, sidenummer, sidestorrelse);
    }

    @GetMapping("/testnorgeperson/fragment")
    @Operation(description = "Søk etter identitet i PDL persondata på fragment av ident og/eller en eller flere navn")
    @ApiResponse(responseCode = "200", description = "Liste over Test-Norge-personer som matcher søket. Listen er tom hvis søket ikke gir treff.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = IdentdataDTO.class))))
    public Flux<IdentdataDTO> getTestnorgeFragment(@Parameter(description = "Fragment av ident og/eller en eller flere navn")
                                                   @RequestParam String fragment,
                                                   @Parameter(description = "Sidenummer ved sortering på 'sistOppdatert' og nyeste først")
                                                   @RequestParam(required = false, defaultValue = "0") Integer sidenummer,
                                                   @Parameter(description = "Sidestørrelse ved sortering på 'sistOppdatert' og nyeste først")
                                                   @RequestParam(required = false, defaultValue = "10") Integer sidestorrelse) {

        return dollySearchConsumer.getTestnorgeIdenterFragment(fragment, sidenummer, sidestorrelse);
    }

    @GetMapping("/gruppe/fragment")
    @Operation(description = "Hent grupper basert på fragment av gruppenavn og eller gruppeId nummer")
    @ApiResponse(responseCode = "200", description = "Liste over testgrupper som matcher søket. Listen er tom hvis søket ikke gir treff.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = GruppeFragment.class))))
    public Flux<GruppeFragment> getGrupperByFragment(@RequestParam(value = "fragment") String fragment) {

        return dollyBackendConsumer.getGruppeByFragment(fragment);
    }

    @GetMapping("/bestilling/fragment")
    @Operation(description = "Hent Bestillinger basert på fragment")
    @ApiResponse(responseCode = "200", description = "Liste over bestillinger som matcher søket. Listen er tom hvis søket ikke gir treff.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = BestillingFragment.class))))
    public Flux<BestillingFragment> getBestillingerByFragment(@RequestParam(value = "fragment") String fragment) {

        return dollyBackendConsumer.getBestillingByFragment(fragment);
    }
}