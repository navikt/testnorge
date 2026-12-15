package no.nav.dolly.bestilling.service;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.bestilling.ClientRegister;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ValidationService {

    private final List<ClientRegister> registre;

    public Mono<Void> validate(RsDollyUtvidetBestilling bestilling) {

        return Flux.fromIterable(registre)
                .flatMap(reg -> reg.validate(bestilling))
                .filter(StringUtils::isNotBlank)
                .collectList()
                .flatMap(feil -> feil.isEmpty() ? Mono.empty() :
                        Mono.error(new DollyFunctionalException(String.join("\n", feil))));
    }
}
