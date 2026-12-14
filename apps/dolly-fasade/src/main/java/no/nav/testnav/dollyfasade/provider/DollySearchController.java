package no.nav.testnav.dollyfasade.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumer.DollySearchConsumer;
import no.nav.testnav.dollyfasade.logging.UserLogger;
import no.nav.testnav.dollyfasade.provider.annotation.ApiBadRequestResponse;
import no.nav.testnav.dollyfasade.provider.annotation.ApiErrorResponses;
import no.nav.testnav.libs.dto.dollysearchservice.v1.ElasticTyper;
import no.nav.testnav.libs.dto.dollysearchservice.v1.Kategori;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchRequest;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@UserLogger
@ApiErrorResponses
@ApiBadRequestResponse
@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class DollySearchController {

    private final DollySearchConsumer dollySearchConsumer;

    @PostMapping("personer")
    @Operation(description = "Henter Dolly-personer som matcher både søk i registre og søk av persondetaljer i PDL")
    @ApiResponse(responseCode = "200", description = "Søkeresultat med personer som matcher søkekriteriene.",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = SearchResponse.class)))
    public Mono<SearchResponse> getPersoner(@RequestParam(required = false) List<ElasticTyper> registreRequest,
                                            @RequestBody SearchRequest request) {

        return dollySearchConsumer.search(registreRequest, request);
    }

    @GetMapping("/typer")
    @Operation(description = "Henter alle søketyper mot registre")
    @ApiResponse(responseCode = "200", description = "Liste over søkekategorier og felter for registrene.",
            content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = Kategori.class))))
    public Flux<Kategori> getKategorier() {

        return dollySearchConsumer.getTyper();
    }
}
