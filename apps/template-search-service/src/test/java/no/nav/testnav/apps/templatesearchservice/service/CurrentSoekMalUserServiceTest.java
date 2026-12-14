package no.nav.testnav.apps.templatesearchservice.service;

import no.nav.testnav.apps.templatesearchservice.consumers.DollyBackendConsumer;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOwner;
import no.nav.testnav.libs.reactivesecurity.action.GetAuthenticatedToken;
import no.nav.testnav.libs.reactivesecurity.action.GetUserInfo;
import no.nav.testnav.libs.securitycore.domain.Token;
import no.nav.testnav.libs.securitycore.domain.UserInfoExtended;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@ExtendWith(MockitoExtension.class)
class CurrentSoekMalUserServiceTest {

    private static final String HASHED_BANK_ID = "a99799e1712f12229f9888b48f33da414dc58e803f11848653699a319ca43344";

    @Mock
    private GetAuthenticatedToken getAuthenticatedToken;

    @Mock
    private GetUserInfo getUserInfo;

    @Mock
    private DollyBackendConsumer dollyBackendConsumer;

    private CurrentSoekMalUserService currentUserService;

    @BeforeEach
    void setUp() {
        currentUserService = new CurrentSoekMalUserService(
                getAuthenticatedToken,
                getUserInfo,
                dollyBackendConsumer,
                new SoekMalValidationService(JsonMapper.builder().build()));
    }

    @Test
    void shouldUseExactHashedBankIdFromUserJwt() {
        var token = Token.builder()
                .clientCredentials(false)
                .userId("tokenx-value-must-not-be-persisted")
                .build();
        var userInfo = new UserInfoExtended(
                HASHED_BANK_ID,
                "889640782",
                "issuer",
                "BankID-bruker",
                null,
                "epost",
                true,
                List.of());

        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        StepVerifier.create(currentUserService.getCurrentUser())
                .assertNext(owner -> {
                    assertThat(owner.brukerId()).isEqualTo(HASHED_BANK_ID);
                    assertThat(owner.brukerId()).isNotEqualTo(token.getUserId());
                    assertThat(owner.brukertype()).isEqualTo(SoekMalBrukerType.BANKID);
                })
                .verifyComplete();

        StepVerifier.create(currentUserService.getAuthenticatedUser())
                .assertNext(owner -> {
                    assertThat(owner.brukerId()).isEqualTo(HASHED_BANK_ID);
                    assertThat(owner.brukertype()).isEqualTo(SoekMalBrukerType.BANKID);
                })
                .verifyComplete();

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldResolveAuthenticatedAzureUserWithoutLookingUpActiveTeam() {
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(
                Token.builder().clientCredentials(false).build()));
        when(getUserInfo.call()).thenReturn(Mono.just(new UserInfoExtended(
                "azure-user-id", null, "issuer", "Azure-bruker", null, "epost", false, List.of())));

        StepVerifier.create(currentUserService.getAuthenticatedUser())
                .expectNext(new SoekMalOwner(
                        "azure-user-id", "Azure-bruker", SoekMalBrukerType.AZURE))
                .verifyComplete();

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldUseAzureOwnerWhenNoTeamIsActiveInDolly() {
        var token = Token.builder()
                .clientCredentials(false)
                .build();
        var userInfo = new UserInfoExtended(
                "azure-user-id",
                null,
                "issuer",
                "Azure-bruker",
                null,
                "epost",
                false,
                List.of());
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.empty());

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectNext(new SoekMalOwner(
                        "azure-user-id",
                        "Azure-bruker",
                        SoekMalBrukerType.AZURE))
                .verifyComplete();
    }

    @Test
    void shouldRejectClientCredentialsWithoutLoadingUserInfo() {
        var token = Token.builder()
                .clientCredentials(true)
                .build();
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectError(AccessDeniedException.class)
                .verify();

        StepVerifier.create(currentUserService.getAuthenticatedUser())
                .expectError(AccessDeniedException.class)
                .verify();

        verify(getUserInfo, never()).call();
    }

    @Test
    void shouldRejectPlainPersonIdentifierAsUserId() {
        var token = Token.builder()
                .clientCredentials(false)
                .build();
        var userInfo = new UserInfoExtended(
                "41010100044",
                "889640782",
                "issuer",
                "BankID-bruker",
                null,
                "epost",
                true,
                List.of());
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST))
                .verify();
    }

    @Test
    void shouldUseTeamOwnerFromDolly() {
        var token = Token.builder()
                .clientCredentials(false)
                .build();
        var userInfo = new UserInfoExtended(
                "azure-user-id",
                null,
                "issuer",
                "Azure-bruker",
                null,
                "epost",
                false,
                List.of());
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.just("team-bruker-id-42"));

        StepVerifier.create(currentUserService.getCurrentUser())
                .assertNext(owner -> {
                    assertThat(owner.brukerId()).isEqualTo("team-bruker-id-42");
                    assertThat(owner.brukernavn()).isEqualTo("team-bruker-id-42");
                    assertThat(owner.brukertype()).isEqualTo(SoekMalBrukerType.TEAM);
                })
                .verifyComplete();
    }

    @Test
    void shouldResolveDifferentUsersToSameTeamOwner() {
        var token = Token.builder()
                .clientCredentials(false)
                .build();
        var firstUser = new UserInfoExtended(
                "azure-user-id-1",
                null,
                "issuer",
                "Første bruker",
                null,
                "epost",
                false,
                List.of());
        var secondUser = new UserInfoExtended(
                "azure-user-id-2",
                null,
                "issuer",
                "Andre bruker",
                null,
                "epost",
                false,
                List.of());
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call())
                .thenReturn(Mono.just(firstUser))
                .thenReturn(Mono.just(secondUser));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.just("team-bruker-id-42"));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectNext(new SoekMalOwner(
                        "team-bruker-id-42",
                        "team-bruker-id-42",
                        SoekMalBrukerType.TEAM))
                .verifyComplete();
        StepVerifier.create(currentUserService.getCurrentUser())
                .expectNext(new SoekMalOwner(
                        "team-bruker-id-42",
                        "team-bruker-id-42",
                        SoekMalBrukerType.TEAM))
                .verifyComplete();
    }

    @Test
    void shouldRejectMalformedTeamFromDolly() {
        var token = Token.builder()
                .clientCredentials(false)
                .build();
        var userInfo = new UserInfoExtended(
                "azure-user-id",
                null,
                "issuer",
                "Azure-bruker",
                null,
                "epost",
                false,
                List.of());
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.just("41010100044"));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectError(AccessDeniedException.class)
                .verify();
    }

    @Test
    void shouldRejectNamespacedTeamFromDolly() {
        var token = Token.builder()
                .clientCredentials(false)
                .build();
        var userInfo = new UserInfoExtended(
                "azure-user-id",
                null,
                "issuer",
                "Azure-bruker",
                null,
                "epost",
                false,
                List.of());
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(token));
        when(getUserInfo.call()).thenReturn(Mono.just(userInfo));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId())
                .thenReturn(Mono.just("dolly-backend-dev:team-bruker-id-42"));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectError(AccessDeniedException.class)
                .verify();
    }

    @Test
    void shouldNotFallBackToAzureOwnerWhenDollyIsUnavailable() {
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(Token.builder()
                .clientCredentials(false)
                .build()));
        when(getUserInfo.call()).thenReturn(Mono.just(azureUserInfo()));
        var failure = new ResponseStatusException(SERVICE_UNAVAILABLE, "Dolly utilgjengelig", new IllegalStateException());
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.error(failure));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectErrorMatches(error -> error == failure)
                .verify();
    }

    @Test
    void shouldResolveCurrentTeamOnEachRequest() {
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(Token.builder()
                .clientCredentials(false)
                .build()));
        when(getUserInfo.call()).thenReturn(Mono.just(azureUserInfo()));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId())
                .thenReturn(Mono.just("team-bruker-id-42"))
                .thenReturn(Mono.empty())
                .thenReturn(Mono.just("team-bruker-id-43"));

        StepVerifier.create(currentUserService.getCurrentUser())
                .expectNext(new SoekMalOwner(
                        "team-bruker-id-42",
                        "team-bruker-id-42",
                        SoekMalBrukerType.TEAM))
                .verifyComplete();
        StepVerifier.create(currentUserService.getCurrentUser())
                .expectNext(new SoekMalOwner(
                        "azure-user-id",
                        "Azure-bruker",
                        SoekMalBrukerType.AZURE))
                .verifyComplete();
        StepVerifier.create(currentUserService.getCurrentUser())
                .expectNext(new SoekMalOwner(
                        "team-bruker-id-43",
                        "team-bruker-id-43",
                        SoekMalBrukerType.TEAM))
                .verifyComplete();
    }

    private static UserInfoExtended azureUserInfo() {
        return new UserInfoExtended(
                "azure-user-id", null, "issuer", "Azure-bruker", null, "epost", false, List.of());
    }
}
