package no.nav.testnav.apps.templatesearchservice.provider;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import no.nav.testnav.apps.templatesearchservice.domain.OppdaterSoekMalRequest;
import no.nav.testnav.apps.templatesearchservice.domain.OpprettSoekMalRequest;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOversiktResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.service.SoekMalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Locale;

import static org.springframework.http.HttpStatus.NO_CONTENT;

@RestController
@RequestMapping("/api/v1/{soekType}/maler/personer")
@RequiredArgsConstructor
public class SoekMalController {

    private static final String SOEK_TYPE_BESKRIVELSE = "Søketype: tenor eller dolly";

    private final SoekMalService malService;

    @PostMapping
    @Operation(description = "Opprett eller oppdater en søkemal for innlogget bruker")
    public Mono<ResponseEntity<SoekMalResponse>> save(
            @Parameter(description = SOEK_TYPE_BESKRIVELSE) @PathVariable SoekType soekType,
            @Valid @RequestBody OpprettSoekMalRequest request
    ) {
        return malService.save(soekType, request)
                .map(result -> {
                    if (result.opprettet()) {
                        return ResponseEntity
                                .created(URI.create("/api/v1/%s/maler/personer/%d".formatted(
                                        soekType.name().toLowerCase(Locale.ROOT),
                                        result.mal().id())))
                                .body(result.mal());
                    }
                    return ResponseEntity.ok(result.mal());
                });
    }

    @GetMapping("/brukerId/{brukerId}")
    @Operation(description = "Hent tilgjengelige søkemaler for angitt brukerId eller ALLE")
    public Flux<SoekMalResponse> getMaler(
            @Parameter(description = SOEK_TYPE_BESKRIVELSE) @PathVariable SoekType soekType,
            @PathVariable String brukerId
    ) {
        return malService.getMaler(soekType, brukerId);
    }

    @GetMapping("/oversikt")
    @Operation(description = "Hent oversikt over brukere med tilgjengelige søkemaler")
    public Mono<SoekMalOversiktResponse> getMalOversikt(
            @Parameter(description = SOEK_TYPE_BESKRIVELSE) @PathVariable SoekType soekType
    ) {
        return malService.getMalOversikt(soekType);
    }

    @PatchMapping("/{id}")
    @Operation(description = "Endre navn på egen søkemal")
    public Mono<SoekMalResponse> updateMalNavn(
            @Parameter(description = SOEK_TYPE_BESKRIVELSE) @PathVariable SoekType soekType,
            @PathVariable Long id,
            @Valid @RequestBody OppdaterSoekMalRequest request
    ) {
        return malService.updateMalNavn(soekType, id, request.malNavn());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(NO_CONTENT)
    @Operation(description = "Slett egen søkemal")
    public Mono<Void> delete(
            @Parameter(description = SOEK_TYPE_BESKRIVELSE) @PathVariable SoekType soekType,
            @PathVariable Long id
    ) {
        return malService.delete(soekType, id);
    }
}
