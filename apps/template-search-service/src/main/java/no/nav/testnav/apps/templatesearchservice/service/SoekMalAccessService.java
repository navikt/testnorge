package no.nav.testnav.apps.templatesearchservice.service;

import lombok.RequiredArgsConstructor;
import no.nav.testnav.apps.templatesearchservice.consumers.BrukerServiceConsumer;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOwner;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.repository.SoekMalRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SoekMalAccessService {

    private final SoekMalRepository malRepository;
    private final BrukerServiceConsumer brukerServiceConsumer;

    public Flux<SoekMal> getAccessibleMaler(SoekMalOwner currentUser, SoekType soekType) {

        return switch (currentUser.brukertype()) {
            case AZURE, TEAM -> malRepository.findBySoekTypeAndBrukertypeIn(
                    soekType,
                    Set.of(SoekMalBrukerType.AZURE, SoekMalBrukerType.TEAM));
            case BANKID -> getAccessibleBankIdMaler(currentUser, soekType);
        };
    }

    private Flux<SoekMal> getAccessibleBankIdMaler(SoekMalOwner currentUser, SoekType soekType) {

        return brukerServiceConsumer.getKollegaerIOrganisasjon(currentUser.brukerId())
                .map(response -> {
                    var brukerIds = new LinkedHashSet<>(response.brukere());
                    brukerIds.add(currentUser.brukerId());
                    return brukerIds;
                })
                .flatMapMany(brukerIds -> malRepository.findBySoekTypeAndBrukertypeAndBrukerIdIn(
                        soekType,
                        SoekMalBrukerType.BANKID,
                        brukerIds));
    }
}
