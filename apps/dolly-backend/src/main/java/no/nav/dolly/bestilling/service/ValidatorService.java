package no.nav.dolly.bestilling.service;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ValidatorService {

    private final List<ValidationClientRegister> registre;
    private final JsonMapper jsonMapper;

    public Mono<Void> valider(RsDollyUtvidetBestilling bestilling) {

        return Flux.fromIterable(registre)
                .flatMap(reg -> reg.valider(bestilling)
                        .filter(StringUtils::isNotBlank)
                        .map(status -> Map.entry(String.join(",", reg.getBestillingsfelter()), toMeldinger(status))))
                .collectMap(Map.Entry::getKey, Map.Entry::getValue, LinkedHashMap::new)
                .flatMap(feil -> feil.isEmpty() ? Mono.empty() :
                        Mono.error(new DollyFunctionalException(jsonMapper.writeValueAsString(feil))));
    }

    private static List<String> toMeldinger(String status) {

        return status.lines()
                .map(String::strip)
                .filter(StringUtils::isNotBlank)
                .toList();
    }
}
