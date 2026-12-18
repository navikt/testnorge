package no.nav.dolly.util;

import lombok.experimental.UtilityClass;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;

import java.util.Set;

@UtilityClass
public class EnvironmentValidationUtil {

    public static String validateEnvironments(RsDollyUtvidetBestilling bestilling, boolean requested,
                                                    Set<String> miljoer, String system) {

        if (requested && bestilling.getEnvironments().isEmpty()) {
            return "Du må velge minst ett av miljøene [%s] i environments for å bestille %s. %n"
                    .formatted(String.join(", ", miljoer), system);
        }

        var ugyldigeMiljoerIBestillingen = bestilling.getEnvironments().stream()
                .filter(env -> !miljoer.contains(env))
                .toList();

        if (requested && !ugyldigeMiljoerIBestillingen.isEmpty()) {
            return "Miljø(ene) [%s] er ikke støttet ved bestilling av %s. %n"
                    .formatted(String.join(", ", ugyldigeMiljoerIBestillingen), system);
        }

        return "";
    }
}