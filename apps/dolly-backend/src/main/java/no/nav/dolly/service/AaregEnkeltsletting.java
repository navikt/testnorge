package no.nav.dolly.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.aareg.AaregConsumer;
import no.nav.dolly.exceptions.DollyFunctionalException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import static no.nav.dolly.bestilling.aareg.AaregClient.MILJOER_SUPPORTED;

@Slf4j
@Service
@RequiredArgsConstructor
public class AaregEnkeltsletting {

    private final AaregConsumer aaregConsumer;

    public Mono<Void> slett(String miljoe, long navArbeidsforholdId) {

        if (!MILJOER_SUPPORTED.contains(miljoe) || navArbeidsforholdId <= 0) {
            return Mono.error(new DollyFunctionalException("Velg et gyldig arbeidsforhold"));
        }
        return aaregConsumer.slettArbeidsforhold(miljoe, navArbeidsforholdId)
                .doOnSuccess(_ -> log.info("Slettet arbeidsforhold i Aareg, miljø {}", miljoe))
                .onErrorMap(_ -> new DollyFunctionalException("Dolly kunne ikke slette arbeidsforholdet i Aareg"));
    }
}
