package no.nav.dolly.util;

import lombok.experimental.UtilityClass;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.apache.commons.lang3.StringUtils;
import reactor.core.publisher.Mono;

@UtilityClass
public class EnvironmentValidationUtil {

    public static Mono<String> validateEnvironments(RsDollyUtvidetBestilling bestilling, boolean requested, String system) {
        if (requested && bestilling.getEnvironments().stream().noneMatch(StringUtils::isNotBlank)) {
            return Mono.just("Du må velge minst ett miljø i environments for å bestille %s.".formatted(system));
        }
        return Mono.empty();
    }
}
