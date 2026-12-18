package no.nav.dolly.bestilling.service;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ValidatorService {

    private final List<ValidationClientRegister> registre;

    public Mono<Void> valider(RsDollyUtvidetBestilling bestilling) {

        return Flux.fromIterable(registre)
                .flatMap(reg -> reg.valider(bestilling)
                        .filter(StringUtils::isNotBlank)
                        .map(status -> "%s: %s".formatted(String.join(",", reg.getBestillingsfelter()), status)))
                .collectList()
                .flatMap(feil -> feil.isEmpty() ? Mono.empty() :
                        Mono.error(new DollyFunctionalException(String.join("\n", feil))));
    }
}
