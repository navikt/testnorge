package no.nav.dolly.bestilling;

import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import reactor.core.publisher.Mono;

import java.util.Set;

public interface ValidationClientRegister extends ClientRegister {

    /**
     * @return Felt eller felter skal skrives eksagt som RsDollyBestilling
     */
    Set<String> getBestillingsfelter();

    Mono<String> valider(RsDollyUtvidetBestilling bestilling);
}
