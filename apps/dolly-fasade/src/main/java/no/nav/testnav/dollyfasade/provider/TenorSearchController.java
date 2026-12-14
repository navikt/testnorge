package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.TenorSearchConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.InfoType;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.Lookups;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.TenorOversiktResponse;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.TenorRequest;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.TenorResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequestMapping("/api/v1/tenor")
@RequiredArgsConstructor
public class TenorSearchController {

    private final TenorSearchConsumer tenorSearchConsumer;

    @Operation(description = "Henter oversikt på Test-Norge personer i samsvar med søkekriterier")
    @PostMapping(path = "/personer/oversikt", produces = "application/json", consumes = "application/json")
    @ApiResponse(responseCode = "200", description = "Oversikt over testpersoner som matcher søket, med treffantall og paginering.", useReturnTypeSchema = true)
    public Mono<TenorOversiktResponse> getTestdata(@RequestBody TenorRequest searchData,
                                                   @Schema(description = "Antall resultater per side")
                                                   @RequestParam(required = false) Integer antall,
                                                   @Schema(description = "Sidenummer")
                                                   @RequestParam(required = false) Integer side,
                                                   @Schema(description = "Seed for paginering")
                                                   @RequestParam(required = false) Integer seed) {

        return tenorSearchConsumer.getTestdataOversikt(searchData, antall, side, seed, null);
    }

    @Operation(description = """
                             Henter testpersoner i samsvar med søkekriterier.
                             
                             Dette endepunktet har flere valg for granularitet på respons; brukes når mer informasjon er nødvendig.
                             """)
    @PostMapping(path = "/personer", produces = "application/json", consumes = "application/json")
    @ApiResponse(responseCode = "200", description = "Testpersoner med opplysningene valgt gjennom type og fields.", useReturnTypeSchema = true)
    public Mono<TenorResponse> getTestdata(@RequestBody TenorRequest searchData,
                                           @Parameter(description = "InfoType, kategori felter som skal returneres")
                                           @RequestParam(required = false) InfoType type,
                                           @Schema(description = "Felter (kommaseparert liste) som skal returneres, når InfoType er 'Spesifikt'")
                                           @RequestParam(required = false) String fields,
                                           @Schema(description = "Antall resultater per side")
                                           @RequestParam(required = false) Integer antall,
                                           @Schema(description = "Sidenummer")
                                           @RequestParam(required = false) Integer side,
                                           @Schema(description = "Seed for paginering")
                                           @RequestParam(required = false) Integer seed) {

        return tenorSearchConsumer.getTestdata(searchData, type, fields, antall, side, seed);
    }

    @Operation(description = "Tenor-søk har mange og kompliserte søkekriterier, dette endepunktet gir oversikt over hvilke verdier som kan brukes for oppslag.")
    @GetMapping("/personer/domain")
    @ApiResponse(responseCode = "200", description = "Liste over tillatte oppslagsverdier for valgt kategori.", useReturnTypeSchema = true)
    public Mono<List<String>> getTestdataDomain(@Parameter(description = "Velg liste av verdier for oppslag")
                                                @RequestParam Lookups lookup) {

        return tenorSearchConsumer.getLookup(lookup);
    }
}
