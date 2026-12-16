package no.nav.registre.varslingerservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import no.nav.registre.varslingerservice.domain.Nyhet;
import no.nav.registre.varslingerservice.domain.NyhetRequest;
import no.nav.registre.varslingerservice.service.NyhetService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/api/v1/nyhet", produces = MediaType.APPLICATION_JSON_VALUE)
class NyhetController {

    private final NyhetService service;

    @GetMapping
    @Operation(summary = "Hent alle nyheter")
    List<Nyhet> hentAlle() {
        return service.hentAlle();
    }

    @GetMapping("/siste")
    @Operation(summary = "Hent siste/gjeldende nyhet")
    Nyhet hentGjeldendeNyhet() {
        return service.hentSisteNyhet();
    }


    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Opprett en nyhet (Dolly-admin)")
    Nyhet opprett(@RequestBody NyhetRequest request) {
        return service.opprett(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Oppdater en nyhet (Dolly-admin)")
    void oppdater(@PathVariable("id") long id, @RequestBody NyhetRequest request) {
        service.oppdater(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Slett en nyhet (Dolly-admin)")
    void slett(@PathVariable("id") long id) {
        service.slett(id);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail handleStatus(ResponseStatusException exception) {
        return exception.getBody();
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
    ProblemDetail handleInvalidInput() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Ugyldig forespørsel for nyhet.");
    }
}
