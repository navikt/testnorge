package no.nav.testnav.apps.templatesearchservice.service;

import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.consumers.DollyBackendConsumer;
import no.nav.testnav.apps.templatesearchservice.consumers.dto.DollyTeamDTO;
import no.nav.testnav.apps.templatesearchservice.domain.OpprettSoekMalRequest;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOwner;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalResponse;
import no.nav.testnav.apps.templatesearchservice.repository.SoekMalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@ExtendWith(MockitoExtension.class)
class SoekMalServiceTest {

    private static final Instant CREATED = Instant.parse("2026-01-01T10:00:00Z");
    private static final SoekMalOwner TEAM_OWNER = new SoekMalOwner(
            "team-bruker-id-42", "team-bruker-id-42", SoekMalBrukerType.TEAM);

    @Mock
    private CurrentSoekMalUserService currentUserService;

    @Mock
    private SoekMalAccessService accessService;

    @Mock
    private DollyBackendConsumer dollyBackendConsumer;

    @Mock
    private SoekMalRepository malRepository;

    private JsonMapper jsonMapper;
    private SoekMalService malService;
    private SoekMalOwner currentUser;

    @BeforeEach
    void setUp() {
        jsonMapper = JsonMapper.builder().build();
        malService = new SoekMalService(
                currentUserService,
                accessService,
                dollyBackendConsumer,
                new SoekMalValidationService(jsonMapper),
                malRepository,
                jsonMapper);
        currentUser = new SoekMalOwner(
                "azure-id",
                "Testbruker",
                SoekMalBrukerType.AZURE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Min mal", "Min mal, med tegn!"})
    void shouldCreateTemplateWithAuthenticatedOwner(String malNavn) {
        var request = new OpprettSoekMalRequest(
                "  " + malNavn + "  ",
                jsonMapper.readTree("{}"));
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase("azure-id", SoekType.TENOR, malNavn))
                .thenReturn(Mono.empty());
        when(malRepository.save(any())).thenAnswer(invocation -> {
            var mal = invocation.getArgument(0, SoekMal.class);
            mal.setId(42L);
            return Mono.just(mal);
        });

        StepVerifier.create(malService.save(SoekType.TENOR, request))
                .assertNext(result -> {
                    assertThat(result.opprettet()).isTrue();
                    assertThat(result.mal().id()).isEqualTo(42L);
                    assertThat(result.mal().malNavn()).isEqualTo(malNavn);
                })
                .verifyComplete();
    }

    @Test
    void shouldCreateDollySoekTemplateWithSoekType() {
        var request = new OpprettSoekMalRequest(
                "Dolly-mal",
                jsonMapper.readTree("""
                        {"personRequest":{"harBarn":true}}
                        """));
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase("azure-id", SoekType.DOLLY, "Dolly-mal"))
                .thenReturn(Mono.empty());
        when(malRepository.save(argThat(mal -> mal.getSoekType() == SoekType.DOLLY)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(malService.save(SoekType.DOLLY, request))
                .assertNext(result -> {
                    assertThat(result.opprettet()).isTrue();
                    assertThat(result.mal().soekKriterier().get("personRequest").get("harBarn").asBoolean())
                            .isTrue();
                })
                .verifyComplete();
    }

    @Test
    void shouldCreateTemplateWithTeamOwner() {
        var teamOwner = new SoekMalOwner(
                "team-bruker-id-42",
                "team-bruker-id-42",
                SoekMalBrukerType.TEAM);
        var request = new OpprettSoekMalRequest(
                "Team-mal",
                jsonMapper.readTree("{}"));
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(teamOwner));
        when(malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase("team-bruker-id-42", SoekType.TENOR, "Team-mal"))
                .thenReturn(Mono.empty());
        when(malRepository.save(argThat(mal ->
                mal.getBrukerId().equals("team-bruker-id-42") &&
                        mal.getBrukernavn().equals("team-bruker-id-42") &&
                        mal.getBrukertype() == SoekMalBrukerType.TEAM)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(malService.save(SoekType.TENOR, request))
                .assertNext(result -> {
                    assertThat(result.mal().malNavn()).isEqualTo("Team-mal");
                    assertThat(result.opprettet()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    void shouldGetTemplatesForSelectedAccessibleUser() {
        var otherUser = new SoekMalOwner(
                "other-azure-id",
                "Annen bruker",
                SoekMalBrukerType.AZURE);
        var currentUserMal = template(42L, currentUser);
        var otherUserMal = template(43L, otherUser);
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .thenReturn(Flux.just(currentUserMal, otherUserMal));

        StepVerifier.create(malService.getMaler(SoekType.TENOR, "other-azure-id"))
                .assertNext(mal -> assertThat(mal.id()).isEqualTo(43L))
                .verifyComplete();
    }

    @ParameterizedTest
    @EnumSource(value = SoekMalBrukerType.class, names = {"AZURE", "TEAM"})
    void shouldReturnAllAzureAndTeamTemplatesForAlle(SoekMalBrukerType brukertype) {
        var requester = brukertype == SoekMalBrukerType.AZURE ? currentUser : TEAM_OWNER;
        var otherUser = new SoekMalOwner(
                "other-azure-id",
                "Annen bruker",
                SoekMalBrukerType.AZURE);
        var otherTeam = new SoekMalOwner(
                "team-bruker-id-81", "team-bruker-id-81", SoekMalBrukerType.TEAM);
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(requester));
        when(accessService.getAccessibleMaler(requester, SoekType.TENOR))
                .thenReturn(Flux.just(
                        template(42L, currentUser),
                        template(43L, otherUser),
                        template(44L, otherTeam)));

        StepVerifier.create(malService.getMaler(SoekType.TENOR, "ALLE").collectList())
                .assertNext(maler -> assertThat(maler)
                        .extracting(SoekMalResponse::id)
                        .containsExactly(42L, 43L, 44L))
                .verifyComplete();

        verify(currentUserService, never()).getCurrentUser();
        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldFilterTemplatesBySelectedTeam() {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .thenReturn(Flux.just(template(42L, currentUser), template(43L, TEAM_OWNER)));

        StepVerifier.create(malService.getMaler(SoekType.TENOR, TEAM_OWNER.brukerId()))
                .assertNext(mal -> assertThat(mal.id()).isEqualTo(43L))
                .verifyComplete();

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldNotReturnUnavailableBankIdOwnerToAzureUser() {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .thenReturn(Flux.just(template(42L, currentUser), template(43L, TEAM_OWNER)));

        StepVerifier.create(malService.getMaler(SoekType.TENOR, "hashed-bankid-id"))
                .verifyComplete();
    }

    @Test
    void shouldReturnDollyStyleUserOverview() {
        var otherUser = new SoekMalOwner(
                "other-azure-id",
                "Annen bruker",
                SoekMalBrukerType.AZURE);
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .thenReturn(Flux.just(
                        template(42L, currentUser),
                        template(43L, otherUser)));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler())
                        .extracting("brukerId")
                        .containsExactly("ALLE", "other-azure-id", "azure-id"))
                .verifyComplete();

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldRefreshTeamNamesOnEachOverviewWithoutPersistingThem() {
        var teamMal = template(43L, TEAM_OWNER);
        var anotherTeamMal = template(44L, TEAM_OWNER);
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .thenReturn(Flux.just(template(42L, currentUser), teamMal, anotherTeamMal));
        when(dollyBackendConsumer.getTeams())
                .thenReturn(Mono.just(List.of(
                        new DollyTeamDTO(TEAM_OWNER.brukerId(), "Alfa"),
                        new DollyTeamDTO("team-bruker-id-99", "Team uten maler"))))
                .thenReturn(Mono.just(List.of(new DollyTeamDTO(TEAM_OWNER.brukerId(), "Zulu"))));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse(TEAM_OWNER.brukerId(), "Alfa"),
                        new SoekMalBrukerResponse("azure-id", "Testbruker")))
                .verifyComplete();
        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse("azure-id", "Testbruker"),
                        new SoekMalBrukerResponse(TEAM_OWNER.brukerId(), "Zulu")))
                .verifyComplete();

        assertThat(teamMal.getBrukernavn()).isEqualTo(TEAM_OWNER.brukerId());
        assertThat(anotherTeamMal.getBrukernavn()).isEqualTo(TEAM_OWNER.brukerId());
        verify(dollyBackendConsumer, times(2)).getTeams();
        verify(currentUserService, never()).getCurrentUser();
        verifyNoInteractions(malRepository);
    }

    @Test
    void shouldIncludeAlleInTeamUserOverview() {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(TEAM_OWNER));
        when(accessService.getAccessibleMaler(TEAM_OWNER, SoekType.TENOR))
                .thenReturn(Flux.just(template(42L, currentUser), template(43L, TEAM_OWNER)));
        when(dollyBackendConsumer.getTeams()).thenReturn(
                Mono.just(List.of(new DollyTeamDTO(TEAM_OWNER.brukerId(), "Alfa"))));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse(TEAM_OWNER.brukerId(), "Alfa"),
                        new SoekMalBrukerResponse("azure-id", "Testbruker")))
                .verifyComplete();
    }

    @Test
    void shouldKeepTemplatesVisibleWhenTeamCatalogFails() {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR))
                .thenReturn(Flux.just(template(42L, currentUser), template(43L, TEAM_OWNER)));
        when(dollyBackendConsumer.getTeams()).thenReturn(Mono.error(
                new ResponseStatusException(SERVICE_UNAVAILABLE, "Utilgjengelig", new IllegalStateException())));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse("azure-id", "Testbruker"),
                        new SoekMalBrukerResponse(TEAM_OWNER.brukerId(), "Ukjent team")))
                .verifyComplete();

        verify(currentUserService, never()).getCurrentUser();
        verifyNoInteractions(malRepository);
    }

    @Test
    void shouldKeepDeletedTeamVisibleByItsStableOwnerId() {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR)).thenReturn(Flux.just(template(43L, TEAM_OWNER)));
        when(dollyBackendConsumer.getTeams()).thenReturn(Mono.just(List.of()));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse(TEAM_OWNER.brukerId(), "Ukjent team")))
                .verifyComplete();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "Team 41010100044"})
    void shouldUseUnknownTeamForMissingOrUnsafeTeamName(String teamNavn) {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR)).thenReturn(Flux.just(template(43L, TEAM_OWNER)));
        when(dollyBackendConsumer.getTeams()).thenReturn(
                Mono.just(List.of(new DollyTeamDTO(TEAM_OWNER.brukerId(), teamNavn))));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse(TEAM_OWNER.brukerId(), "Ukjent team")))
                .verifyComplete();
    }

    @Test
    void shouldNotExposeAlleForBankIdUser() {
        var bankIdUser = new SoekMalOwner(
                "hashed-id",
                "BankID-bruker",
                SoekMalBrukerType.BANKID);
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(bankIdUser));
        when(accessService.getAccessibleMaler(bankIdUser, SoekType.TENOR))
                .thenReturn(Flux.just(template(42L, bankIdUser)));

        StepVerifier.create(malService.getMaler(SoekType.TENOR, "ALLE"))
                .verifyComplete();
        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler())
                        .extracting("brukerId")
                        .containsExactly("hashed-id"))
                .verifyComplete();

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldPropagateBankIdOrganizationFailureWithoutTeamFallback() {
        var bankIdUser = new SoekMalOwner("hashed-id", "BankID-bruker", SoekMalBrukerType.BANKID);
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(bankIdUser));
        when(accessService.getAccessibleMaler(bankIdUser, SoekType.TENOR)).thenReturn(Flux.error(
                new ResponseStatusException(SERVICE_UNAVAILABLE, "Utilgjengelig", new IllegalStateException())));

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", SERVICE_UNAVAILABLE))
                .verify();
        StepVerifier.create(malService.getMaler(SoekType.TENOR, bankIdUser.brukerId()))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", SERVICE_UNAVAILABLE))
                .verify();

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldReturnOnlyAlleWhenAzureUserHasNoTemplates() {
        when(currentUserService.getAuthenticatedUser()).thenReturn(Mono.just(currentUser));
        when(accessService.getAccessibleMaler(currentUser, SoekType.TENOR)).thenReturn(Flux.empty());

        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler())
                        .extracting("brukerId")
                        .containsExactly("ALLE"))
                .verifyComplete();
    }

    @Test
    void shouldScopeDeleteToAuthenticatedOwner() {
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.deleteByIdAndBrukerIdAndSoekType(42L, "azure-id", SoekType.TENOR)).thenReturn(Mono.just(1L));

        StepVerifier.create(malService.delete(SoekType.TENOR, 42L))
                .verifyComplete();

        verify(malRepository).deleteByIdAndBrukerIdAndSoekType(42L, "azure-id", SoekType.TENOR);
    }

    @Test
    void shouldScopeDeleteToCurrentlyRepresentedTeam() {
        var teamOwner = new SoekMalOwner(
                "team-bruker-id-42",
                "team-bruker-id-42",
                SoekMalBrukerType.TEAM);
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(teamOwner));
        when(malRepository.deleteByIdAndBrukerIdAndSoekType(42L, "team-bruker-id-42", SoekType.TENOR)).thenReturn(Mono.just(1L));

        StepVerifier.create(malService.delete(SoekType.TENOR, 42L))
                .verifyComplete();

        verify(malRepository).deleteByIdAndBrukerIdAndSoekType(42L, "team-bruker-id-42", SoekType.TENOR);
    }

    @Test
    void shouldHideTemplateWhenAuthenticatedOwnerDoesNotMatch() {
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.deleteByIdAndBrukerIdAndSoekType(42L, "azure-id", SoekType.TENOR)).thenReturn(Mono.just(0L));

        StepVerifier.create(malService.delete(SoekType.TENOR, 42L))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", NOT_FOUND))
                .verify();
    }

    @Test
    void shouldRejectDeletingTemplateOwnedByAnotherTeam() {
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(TEAM_OWNER));
        when(malRepository.deleteByIdAndBrukerIdAndSoekType(43L, TEAM_OWNER.brukerId(), SoekType.TENOR)).thenReturn(Mono.just(0L));

        StepVerifier.create(malService.delete(SoekType.TENOR, 43L))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", NOT_FOUND))
                .verify();

        verify(malRepository).deleteByIdAndBrukerIdAndSoekType(43L, TEAM_OWNER.brukerId(), SoekType.TENOR);
        verifyNoInteractions(accessService, dollyBackendConsumer);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Nytt navn", "Nytt navn, med tegn!"})
    void shouldRenameOwnedTemplate(String malNavn) {
        var mal = template(42L, currentUser);
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.findByIdAndBrukerIdAndSoekType(42L, "azure-id", SoekType.TENOR)).thenReturn(Mono.just(mal));
        when(malRepository.save(mal)).thenReturn(Mono.just(mal));

        StepVerifier.create(malService.updateMalNavn(SoekType.TENOR, 42L, malNavn))
                .assertNext(response -> assertThat(response.malNavn()).isEqualTo(malNavn))
                .verifyComplete();

        assertThat(mal.getBrukernavn()).isEqualTo("Testbruker");
        assertThat(mal.getBrukertype()).isEqualTo(SoekMalBrukerType.AZURE);
    }

    @Test
    void shouldRejectRenameForTemplateOwnedByAnotherUser() {
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.findByIdAndBrukerIdAndSoekType(42L, "azure-id", SoekType.TENOR)).thenReturn(Mono.empty());

        StepVerifier.create(malService.updateMalNavn(SoekType.TENOR, 42L, "Nytt navn"))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", NOT_FOUND))
                .verify();
    }

    @Test
    void shouldRejectRenameToExistingName() {
        var mal = template(42L, currentUser);
        when(currentUserService.getCurrentUser()).thenReturn(Mono.just(currentUser));
        when(malRepository.findByIdAndBrukerIdAndSoekType(42L, "azure-id", SoekType.TENOR)).thenReturn(Mono.just(mal));
        when(malRepository.save(mal)).thenReturn(Mono.error(new DataIntegrityViolationException("duplicate")));

        StepVerifier.create(malService.updateMalNavn(SoekType.TENOR, 42L, "Eksisterende navn"))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", CONFLICT))
                .verify();
    }

    private static SoekMal template(Long id, SoekMalOwner owner) {
        return SoekMal.builder()
                .id(id)
                .malNavn("Min mal")
                .soekKriterier("{}")
                .brukerId(owner.brukerId())
                .brukernavn(owner.brukernavn())
                .brukertype(owner.brukertype())
                .opprettet(CREATED)
                .sistOppdatert(CREATED)
                .build();
    }
}
