package no.nav.testnav.apps.templatesearchservice.service;

import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.consumers.BrukerServiceConsumer;
import no.nav.testnav.apps.templatesearchservice.consumers.dto.BrukereDTO;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOwner;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.repository.SoekMalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@ExtendWith(MockitoExtension.class)
class SoekMalAccessServiceTest {

    @Mock
    private SoekMalRepository malRepository;

    @Mock
    private BrukerServiceConsumer brukerServiceConsumer;

    private SoekMalAccessService accessService;

    @BeforeEach
    void setUp() {
        accessService = new SoekMalAccessService(malRepository, brukerServiceConsumer);
    }

    @ParameterizedTest
    @EnumSource(value = SoekMalBrukerType.class, names = {"AZURE", "TEAM"})
    void shouldGetAllAzureAndTeamTemplatesWithoutCallingBrukerService(SoekMalBrukerType brukertype) {
        var currentUser = bruker("current-owner", brukertype);
        var otherUser = bruker("azure-2", SoekMalBrukerType.AZURE);
        var otherUserMal = mal(otherUser);
        var otherTeamMal = mal(bruker("team-bruker-id-42", SoekMalBrukerType.TEAM));
        when(malRepository.findBySoekTypeAndBrukertypeIn(SoekType.TENOR, Set.of(SoekMalBrukerType.AZURE, SoekMalBrukerType.TEAM)))
                .thenReturn(Flux.just(otherUserMal, otherTeamMal));

        StepVerifier.create(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .expectNext(otherUserMal, otherTeamMal)
                .verifyComplete();

        verify(brukerServiceConsumer, never()).getKollegaerIOrganisasjon(currentUser.brukerId());
    }

    @Test
    void shouldLimitBankIdUsersToOrganizationColleagues() {
        var currentUser = bruker("hashed-1", SoekMalBrukerType.BANKID);
        var colleague = bruker("hashed-2", SoekMalBrukerType.BANKID);
        var colleagueMal = mal(colleague);
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(currentUser.brukerId()))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(List.of(colleague.brukerId()))
                        .build()));
        when(malRepository.findBySoekTypeAndBrukertypeAndBrukerIdIn(
                org.mockito.ArgumentMatchers.eq(SoekType.TENOR),
                org.mockito.ArgumentMatchers.eq(SoekMalBrukerType.BANKID),
                argThat(ids -> ids.contains(currentUser.brukerId()) && ids.contains(colleague.brukerId()))))
                .thenReturn(Flux.just(colleagueMal));

        StepVerifier.create(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .expectNext(colleagueMal)
                .verifyComplete();
    }

    @Test
    void shouldPropagateBrukerServiceFailure() {
        var currentUser = bruker("hashed-1", SoekMalBrukerType.BANKID);
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(currentUser.brukerId()))
                .thenReturn(Mono.error(new ResponseStatusException(SERVICE_UNAVAILABLE, "Utilgjengelig", new RuntimeException())));

        StepVerifier.create(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", SERVICE_UNAVAILABLE))
                .verify();

        verify(malRepository, never()).findBySoekTypeAndBrukertypeAndBrukerIdIn(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private static SoekMalOwner bruker(String brukerId, SoekMalBrukerType brukerType) {
        return new SoekMalOwner(brukerId, brukerId, brukerType);
    }

    private static SoekMal mal(SoekMalOwner owner) {
        return SoekMal.builder()
                .id((long) owner.brukerId().hashCode())
                .malNavn("Mal")
                .soekKriterier("{}")
                .brukerId(owner.brukerId())
                .brukernavn(owner.brukernavn())
                .brukertype(owner.brukertype())
                .build();
    }
}
