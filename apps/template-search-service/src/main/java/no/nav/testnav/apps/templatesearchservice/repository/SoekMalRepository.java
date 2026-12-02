package no.nav.testnav.apps.templatesearchservice.repository;

import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.repository.reactive.ReactiveSortingRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;

@Repository
public interface SoekMalRepository extends
        ReactiveCrudRepository<SoekMal, Long>,
        ReactiveSortingRepository<SoekMal, Long> {

    Mono<SoekMal> findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase(
            String brukerId,
            SoekType soekType,
            String malNavn);

    Flux<SoekMal> findBySoekTypeAndBrukertypeIn(
            SoekType soekType,
            Collection<SoekMalBrukerType> brukertyper);

    Flux<SoekMal> findBySoekTypeAndBrukertypeAndBrukerIdIn(
            SoekType soekType,
            SoekMalBrukerType brukertype,
            Collection<String> brukerIds);

    Mono<Long> deleteByIdAndBrukerIdAndSoekType(Long id, String brukerId, SoekType soekType);

    Mono<SoekMal> findByIdAndBrukerIdAndSoekType(Long id, String brukerId, SoekType soekType);
}
