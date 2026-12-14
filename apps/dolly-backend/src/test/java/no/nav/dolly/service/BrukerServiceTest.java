package no.nav.dolly.service;

import no.nav.dolly.domain.jpa.Bruker;
import no.nav.dolly.domain.jpa.BrukerFavoritter;
import no.nav.dolly.domain.jpa.Team;
import no.nav.dolly.domain.jpa.Testgruppe;
import no.nav.dolly.exceptions.NotFoundException;
import no.nav.dolly.repository.BrukerFavoritterRepository;
import no.nav.dolly.repository.BrukerRepository;
import no.nav.dolly.repository.TeamRepository;
import no.nav.dolly.repository.TestgruppeRepository;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import no.nav.testnav.libs.reactivesecurity.action.GetUserInfo;
import no.nav.testnav.libs.securitycore.domain.UserInfoExtended;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static no.nav.testnav.libs.reactivecore.web.WebClientHeader.USER_ID;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BrukerServiceTest {

    private static final Long ID = 1L;
    private static final String BRUKERID = "123";
    private static final String BRUKERID2 = "1234";

    @Mock
    private BrukerRepository brukerRepository;

    @Mock
    private GetUserInfo getUserInfo;

    @Mock
    private CurrentAuthenticationService currentAuthenticationService;

    @Mock
    private UserInfoExtended userInfo;

    @Mock
    private BrukerFavoritterRepository brukerFavoritterRepository;

    @Mock
    private TestgruppeRepository testgruppeRepository;

    @Mock
    private TeamRepository teamRepository;

    @InjectMocks
    private BrukerService brukerService;

    @Test
    void fetchBruker_kasterIkkeExceptionOgReturnererBrukerHvisBrukerOrTeamBrukerErFunnet() {

        var bruker = Bruker.builder().id(1L).build();

        when(brukerRepository.findByBrukerId(any())).thenReturn(Mono.just(bruker));

        StepVerifier.create(brukerService.fetchBruker("test"))
                .assertNext(bruker1 ->
                        assertThat(bruker1, is(notNullValue())))
                .verifyComplete();
    }

    @Test
    void fetchBruker_kasterExceptionHvisIngenBrukerOrTeamBrukerFunnet() {

        when(brukerRepository.findByBrukerId(any())).thenReturn(Mono.empty());
        StepVerifier.create(brukerService.fetchBruker(BRUKERID))
                .verifyError(NotFoundException.class);
    }

    @Test
    void fetchBrukere() {

        var bruker = Bruker.builder().id(ID).brukerId(BRUKERID).brukertype(BrukerType.AZURE).build();
        when(brukerRepository.findByBrukerId(any())).thenReturn(Mono.just(bruker));
        when(brukerRepository.findByBrukerId(any())).thenReturn(Mono.just(bruker));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.id()).thenReturn(BRUKERID);
        when(userInfo.brukernavn()).thenReturn("brukernavn");

        StepVerifier.create(brukerService.fetchBrukerWithoutTeam())
                .assertNext(bruker1 -> {
                    assertThat(bruker1, is(notNullValue()));
                    assertThat(bruker1.getBrukertype(), is(BrukerType.AZURE));
                })
                .verifyComplete();
    }

    @Test
    void shouldFetchExplicitBrukerWhenTokenUsernameIsPresent() {

        var bruker = Bruker.builder().id(ID).brukerId(BRUKERID).build();
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.brukernavn()).thenReturn("brukernavn");
        when(brukerRepository.findByBrukerId(BRUKERID)).thenReturn(Mono.just(bruker));

        StepVerifier.create(brukerService.fetchBrukerWithoutTeam(BRUKERID))
                .expectNext(bruker)
                .verifyComplete();

        verify(brukerRepository).findByBrukerId(BRUKERID);
        verify(currentAuthenticationService, never()).getAuthUser(any());
    }

    @Test
    void shouldCreateCurrentBrukerWhenExplicitBrukerIsMissing() {

        var bruker = Bruker.builder().brukerId(BRUKERID).build();
        var request = MockServerHttpRequest.get("/api/v1/bruker/" + BRUKERID2).build();
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.brukernavn()).thenReturn("brukernavn");
        when(brukerRepository.findByBrukerId(BRUKERID2)).thenReturn(Mono.empty());
        when(currentAuthenticationService.getAuthUser(getUserInfo)).thenReturn(Mono.just(bruker));
        when(brukerRepository.save(bruker)).thenReturn(Mono.just(bruker));

        StepVerifier.create(brukerService.fetchBrukerWithoutTeam(BRUKERID2)
                        .contextWrite(context -> context.put("requestContext", request)))
                .expectNext(bruker)
                .verifyComplete();

        verify(brukerRepository).save(bruker);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = BRUKERID2)
    void shouldResolveHeaderBrukerWhenTokenUsernameIsMissing(String brukerId) {

        var bruker = Bruker.builder().id(ID).brukerId(BRUKERID).navident("Z123456").build();
        var request = MockServerHttpRequest.get("/api/v1/bruker/current")
                .header(USER_ID, bruker.getNavident())
                .build();
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.brukernavn()).thenReturn(null);
        when(brukerRepository.findByNavident(bruker.getNavident())).thenReturn(Mono.just(bruker));
        when(currentAuthenticationService.getAuthUser(getUserInfo)).thenReturn(Mono.just(bruker));

        StepVerifier.create(brukerService.fetchBrukerWithoutTeam(brukerId)
                        .contextWrite(context -> context.put("requestContext", request)))
                .expectNext(bruker)
                .verifyComplete();

        verify(brukerRepository, never()).findByBrukerId(any());
        verify(brukerRepository, never()).save(any());
    }

    @Test
    void fetchOrCreateBruker_saveKallesVedNotFoundException() {

        var bruker = Bruker.builder().brukerId(BRUKERID2).build();
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.brukernavn()).thenReturn("brukernavn");
        when(brukerRepository.findByBrukerId(BRUKERID2)).thenReturn(Mono.empty());
        when(currentAuthenticationService.getAuthUser(getUserInfo)).thenReturn(Mono.just(bruker));
        when(brukerRepository.save(bruker)).thenReturn(Mono.just(bruker));

        StepVerifier.create(brukerService.fetchOrCreateBruker(BRUKERID2))
                .assertNext(bruker1 -> {
                    assertThat(bruker1, is(notNullValue()));
                    assertThat(bruker1.getBrukerId(), is(BRUKERID2));
                    verify(brukerRepository).save(any());
                })
                .verifyComplete();
    }

    @Test
    void leggTilFavoritter_medGrupperIDer() {

        var testgruppe = Testgruppe.builder().navn("gruppe").hensikt("hen").build();
        var bruker = Bruker.builder().id(ID).brukerId(BRUKERID).build();

        when(brukerRepository.findByBrukerId(BRUKERID)).thenReturn(Mono.just(bruker));
        when(testgruppeRepository.findById(ID)).thenReturn(Mono.just(testgruppe));
        when(brukerFavoritterRepository.save(any())).thenReturn(Mono.just(BrukerFavoritter.builder().gruppeId(ID).build()));
        when(currentAuthenticationService.getAuthUser(getUserInfo)).thenReturn(Mono.just(bruker));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.id()).thenReturn(BRUKERID);
        when(userInfo.brukernavn()).thenReturn("brukernavn");

        StepVerifier.create(brukerService.leggTilFavoritt(ID))
                .assertNext(hentetBruker -> {
                    assertThat(hentetBruker, is(notNullValue()));
                    assertThat(hentetBruker.getBrukerId(), is(BRUKERID));
                    verify(brukerFavoritterRepository).save(any());
                })
                .verifyComplete();
    }

    @Test
    void fjernFavoritter_medGrupperIDer() {

        var bruker = Bruker.builder().id(ID).brukerId(BRUKERID).build();
        var testgruppe = Testgruppe.builder().id(ID).navn("gruppe").hensikt("hen").build();

        when(brukerRepository.findByBrukerId(BRUKERID)).thenReturn(Mono.just(bruker));
        when(brukerFavoritterRepository.deleteByBrukerIdAndGruppeId(ID, ID)).thenReturn(Mono.empty());
        when(testgruppeRepository.findById(ID)).thenReturn(Mono.just(testgruppe));
        when(currentAuthenticationService.getAuthUser(getUserInfo)).thenReturn(Mono.just(bruker));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.id()).thenReturn(BRUKERID);
        when(userInfo.brukernavn()).thenReturn("brukernavn");

        StepVerifier.create(brukerService.fjernFavoritt(ID))
                .assertNext(hentetBruker -> {
                    assertThat(hentetBruker, is(notNullValue()));
                    assertThat(hentetBruker.getBrukerId(), is(BRUKERID));
                    verify(brukerFavoritterRepository).deleteByBrukerIdAndGruppeId(ID, ID);
                })
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldResolveActiveTeamForHeaderBruker(boolean brukerExists) {

        var bruker = Bruker.builder().id(ID).brukerId(BRUKERID).representererTeam(2L).build();
        var team = Team.builder().id(2L).brukerId(3L).build();
        var teamBruker = Bruker.builder().id(3L).brukerId("team-bruker-id-2").build();
        var request = MockServerHttpRequest.get("/api/v1/bruker/current")
                .header(USER_ID, "Z123456")
                .build();
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(userInfo.brukernavn()).thenReturn(null);
        when(brukerRepository.findByNavident("Z123456"))
                .thenReturn(brukerExists ? Mono.just(bruker) : Mono.empty());
        when(currentAuthenticationService.getAuthUser(getUserInfo)).thenReturn(Mono.just(bruker));
        if (!brukerExists) {
            when(brukerRepository.save(bruker)).thenReturn(Mono.just(bruker));
        }
        when(teamRepository.findById(2L)).thenReturn(Mono.just(team));
        when(brukerRepository.findById(3L)).thenReturn(Mono.just(teamBruker));

        StepVerifier.create(brukerService.fetchOrCreateBruker(BRUKERID2)
                        .contextWrite(context -> context.put("requestContext", request)))
                .expectNext(teamBruker)
                .verifyComplete();

        verify(brukerRepository, never()).findByBrukerId(any());
    }
}