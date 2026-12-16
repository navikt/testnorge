package no.nav.dolly.bestilling;

import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

public interface ClientRegister {

    Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress);

    void release(List<String> identer);

    default Set<String> getBestillingsfelter() {
        return Set.of();
    }

    default Mono<String> validate(RsDollyUtvidetBestilling bestilling) {
        return Mono.empty();
    }
}
