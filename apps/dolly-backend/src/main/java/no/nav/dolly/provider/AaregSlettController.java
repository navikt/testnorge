package no.nav.dolly.provider;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.service.AaregEnkeltsletting;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/aareg/{miljoe}/arbeidsforhold")
public class AaregSlettController {

    private final AaregEnkeltsletting service;

    @DeleteMapping("/{navArbeidsforholdId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> slett(@PathVariable String miljoe, @PathVariable long navArbeidsforholdId) {
        return service.slett(miljoe, navArbeidsforholdId);
    }
}
