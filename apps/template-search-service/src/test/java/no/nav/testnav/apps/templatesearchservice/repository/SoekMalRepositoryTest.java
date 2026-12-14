package no.nav.testnav.apps.templatesearchservice.repository;

import no.nav.dolly.libs.test.DollySpringBootTest;
import no.nav.testnav.apps.templatesearchservice.consumers.DollyBackendConsumer;
import no.nav.testnav.apps.templatesearchservice.consumers.dto.DollyTeamDTO;
import no.nav.testnav.apps.templatesearchservice.domain.OpprettSoekMalRequest;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.service.SoekMalService;
import no.nav.testnav.libs.reactivesecurity.action.GetAuthenticatedToken;
import no.nav.testnav.libs.reactivesecurity.action.GetUserInfo;
import no.nav.testnav.libs.securitycore.domain.Token;
import no.nav.testnav.libs.securitycore.domain.UserInfoExtended;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@DollySpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class SoekMalRepositoryTest {

    @Container
    @ServiceConnection
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:15-alpine");

    @Autowired
    private SoekMalRepository malRepository;

    @Autowired
    private SoekMalService malService;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private GetAuthenticatedToken getAuthenticatedToken;

    @MockitoBean
    private GetUserInfo getUserInfo;

    @MockitoBean
    private DollyBackendConsumer dollyBackendConsumer;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.flyway.placeholders.malNameIndexExpression",
                () -> "lower(mal_navn)");
    }

    @BeforeEach
    void cleanDatabase() {
        malRepository.deleteAll()
                .block();
    }

    @Test
    void shouldFindTemplateNameCaseInsensitively() {
        malRepository.save(template("Min mal", "azure-id", SoekMalBrukerType.AZURE)).block();

        StepVerifier.create(malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase(
                        "azure-id",
                        SoekType.TENOR,
                        "MIN MAL"))
                .assertNext(mal -> assertThat(mal.getMalNavn()).isEqualTo("Min mal"))
                .verifyComplete();
    }

    @Test
    void shouldEnforceCaseInsensitiveUniqueNamePerOwner() {
        malRepository.save(template("Min mal", "azure-id", SoekMalBrukerType.AZURE)).block();

        StepVerifier.create(malRepository.save(template("MIN MAL", "azure-id", SoekMalBrukerType.AZURE)))
                .expectError(DataIntegrityViolationException.class)
                .verify();
    }

    @Test
    void shouldScopeMutationsToOwner() {
        var alpha = malRepository.save(template("Alpha", "owner", SoekMalBrukerType.AZURE)).block();

        StepVerifier.create(malRepository.findByIdAndBrukerIdAndSoekType(alpha.getId(), "other-owner", SoekType.TENOR))
                .verifyComplete();
        StepVerifier.create(malRepository.deleteByIdAndBrukerIdAndSoekType(alpha.getId(), "other-owner", SoekType.TENOR))
                .expectNext(0L)
                .verifyComplete();
        StepVerifier.create(malRepository.findByIdAndBrukerIdAndSoekType(alpha.getId(), "owner", SoekType.TENOR))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void shouldAllowSameTemplateNameForDifferentSoekTypes() {
        malRepository.save(template("Min mal", "azure-id", SoekMalBrukerType.AZURE, SoekType.TENOR)).block();

        StepVerifier.create(malRepository.save(
                        template("MIN MAL", "azure-id", SoekMalBrukerType.AZURE, SoekType.DOLLY)))
                .assertNext(mal -> assertThat(mal.getSoekType()).isEqualTo(SoekType.DOLLY))
                .verifyComplete();
        StepVerifier.create(malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase(
                        "azure-id",
                        SoekType.DOLLY,
                        "min mal"))
                .assertNext(mal -> assertThat(mal.getMalNavn()).isEqualTo("MIN MAL"))
                .verifyComplete();
    }

    @Test
    void shouldScopeQueriesAndMutationsToSoekType() {
        var tenorMal = malRepository.save(
                template("Tenor", "owner", SoekMalBrukerType.AZURE, SoekType.TENOR)).block();
        malRepository.save(template("Dolly", "owner", SoekMalBrukerType.AZURE, SoekType.DOLLY)).block();
        malRepository.save(template("Dolly BankID", "bankid-1", SoekMalBrukerType.BANKID, SoekType.DOLLY)).block();

        StepVerifier.create(malRepository.findBySoekTypeAndBrukertypeIn(
                        SoekType.DOLLY,
                        List.of(SoekMalBrukerType.AZURE, SoekMalBrukerType.TEAM)))
                .assertNext(mal -> assertThat(mal.getMalNavn()).isEqualTo("Dolly"))
                .verifyComplete();
        StepVerifier.create(malRepository.findBySoekTypeAndBrukertypeAndBrukerIdIn(
                        SoekType.TENOR,
                        SoekMalBrukerType.BANKID,
                        List.of("bankid-1")))
                .verifyComplete();
        StepVerifier.create(malRepository.findByIdAndBrukerIdAndSoekType(tenorMal.getId(), "owner", SoekType.DOLLY))
                .verifyComplete();
        StepVerifier.create(malRepository.deleteByIdAndBrukerIdAndSoekType(tenorMal.getId(), "owner", SoekType.DOLLY))
                .expectNext(0L)
                .verifyComplete();
        StepVerifier.create(malRepository.findById(tenorMal.getId()))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void shouldMigrateExistingTenorTemplatesToSoekTypeTenor() {
        var migrationConfiguration = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .schemas("existing_tenor_templates")
                .placeholders(Map.of("malNameIndexExpression", "lower(mal_navn)"))
                .target("2");
        migrationConfiguration.load().migrate();

        var flyway = migrationConfiguration.target(MigrationVersion.LATEST).load();
        var jdbcTemplate = new JdbcTemplate(flyway.getConfiguration().getDataSource());
        jdbcTemplate.update("""
                insert into existing_tenor_templates.tenor_person_mal
                    (mal_navn, soek_kriterier, bruker_id, brukernavn, brukertype)
                values ('Eksisterende mal', '{}', 'azure-owner', 'Testbruker', 'AZURE')
                """);

        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "select soek_type from existing_tenor_templates.soek_mal where mal_navn = 'Eksisterende mal'",
                String.class)).isEqualTo("TENOR");
    }

    @Test
    void shouldFilterTemplatesByOwnerTypeAndOrganizationUsers() {
        malRepository.save(template("Azure", "azure-id", SoekMalBrukerType.AZURE)).block();
        malRepository.save(template("BankID 1", "bankid-1", SoekMalBrukerType.BANKID)).block();
        malRepository.save(template("BankID 2", "bankid-2", SoekMalBrukerType.BANKID)).block();
        malRepository.save(template("Team", "team-bruker-id-42", SoekMalBrukerType.TEAM)).block();

        StepVerifier.create(malRepository.findBySoekTypeAndBrukertypeIn(
                        SoekType.TENOR,
                        List.of(SoekMalBrukerType.AZURE, SoekMalBrukerType.TEAM))
                        .collectList())
                .assertNext(maler -> assertThat(maler)
                        .extracting(SoekMal::getBrukerId)
                        .containsExactlyInAnyOrder("azure-id", "team-bruker-id-42"))
                .verifyComplete();
        StepVerifier.create(malRepository.findBySoekTypeAndBrukertypeAndBrukerIdIn(
                        SoekType.TENOR,
                        SoekMalBrukerType.BANKID,
                        List.of("bankid-1")))
                .assertNext(mal -> assertThat(mal.getBrukerId()).isEqualTo("bankid-1"))
                .verifyComplete();
        StepVerifier.create(malRepository.findBySoekTypeAndBrukertypeAndBrukerIdIn(
                        SoekType.TENOR,
                        SoekMalBrukerType.TEAM,
                        List.of("team-bruker-id-42")))
                .assertNext(mal -> assertThat(mal.getBrukerId()).isEqualTo("team-bruker-id-42"))
                .verifyComplete();
    }

    @Test
    void shouldPersistSharedTeamOwnerForDifferentAzureUsers() {
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(Token.builder().clientCredentials(false).build()));
        when(getUserInfo.call())
                .thenReturn(Mono.just(azureUser("azure-user-1")))
                .thenReturn(Mono.just(azureUser("azure-user-2")));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.just("team-bruker-id-42"));
        var request = new OpprettSoekMalRequest("Felles mal", jsonMapper.createObjectNode());

        StepVerifier.create(malService.save(SoekType.TENOR, request)
                        .then(malService.save(SoekType.TENOR, request))
                        .flatMap(result -> malRepository.findById(result.mal().id())))
                .assertNext(mal -> {
                    assertThat(mal.getBrukerId()).isEqualTo("team-bruker-id-42");
                    assertThat(mal.getBrukertype()).isEqualTo(SoekMalBrukerType.TEAM);
                })
                .verifyComplete();
        StepVerifier.create(malRepository.count())
                .expectNext(1L)
                .verifyComplete();
    }

    @Test
    void shouldReadAzureAndTeamTemplatesWithCurrentNamesWithoutChangingStoredOwners() {
        var firstTeam = template("Team 1", "team-bruker-id-42", SoekMalBrukerType.TEAM);
        firstTeam.setBrukernavn(firstTeam.getBrukerId());
        var secondTeam = template("Team 2", "team-bruker-id-81", SoekMalBrukerType.TEAM);
        secondTeam.setBrukernavn(secondTeam.getBrukerId());
        malRepository.save(template("Azure", "other-azure-user", SoekMalBrukerType.AZURE)).block();
        var savedFirstTeam = malRepository.save(firstTeam).block();
        malRepository.save(secondTeam).block();
        malRepository.save(template("BankID", "bankid-owner", SoekMalBrukerType.BANKID)).block();

        when(getAuthenticatedToken.call()).thenReturn(Mono.just(Token.builder().clientCredentials(false).build()));
        when(getUserInfo.call()).thenReturn(Mono.just(azureUser("azure-user")));
        when(dollyBackendConsumer.getTeams()).thenReturn(Mono.just(List.of(
                new DollyTeamDTO(firstTeam.getBrukerId(), "Alfa"),
                new DollyTeamDTO(secondTeam.getBrukerId(), "Beta"))));

        StepVerifier.create(malService.getMaler(SoekType.TENOR, "ALLE").collectList())
                .assertNext(maler -> assertThat(maler)
                        .extracting(SoekMalResponse::malNavn)
                        .containsExactly("Azure", "Team 1", "Team 2"))
                .verifyComplete();
        StepVerifier.create(malService.getMaler(SoekType.TENOR, firstTeam.getBrukerId()))
                .assertNext(mal -> assertThat(mal.id()).isEqualTo(savedFirstTeam.getId()))
                .verifyComplete();
        StepVerifier.create(malService.getMalOversikt(SoekType.TENOR))
                .assertNext(response -> assertThat(response.brukereMedMaler()).containsExactly(
                        new SoekMalBrukerResponse("ALLE", "ALLE"),
                        new SoekMalBrukerResponse(firstTeam.getBrukerId(), "Alfa"),
                        new SoekMalBrukerResponse(secondTeam.getBrukerId(), "Beta"),
                        new SoekMalBrukerResponse("other-azure-user", "Testbruker")))
                .verifyComplete();
        StepVerifier.create(malRepository.findBySoekTypeAndBrukertypeIn(SoekType.TENOR, List.of(SoekMalBrukerType.TEAM)))
                .assertNext(mal -> assertThat(mal.getBrukernavn()).isEqualTo(mal.getBrukerId()))
                .assertNext(mal -> assertThat(mal.getBrukernavn()).isEqualTo(mal.getBrukerId()))
                .verifyComplete();
        StepVerifier.create(malRepository.count())
                .expectNext(4L)
                .verifyComplete();

        verify(dollyBackendConsumer).getTeams();
        verify(dollyBackendConsumer, never()).getRepresentererTeamBrukerId();
    }

    @Test
    void shouldNotPersistPersonalTemplateWhenTeamLookupFails() {
        when(getAuthenticatedToken.call()).thenReturn(Mono.just(Token.builder().clientCredentials(false).build()));
        when(getUserInfo.call()).thenReturn(Mono.just(azureUser("azure-user")));
        when(dollyBackendConsumer.getRepresentererTeamBrukerId()).thenReturn(Mono.error(
                new ResponseStatusException(SERVICE_UNAVAILABLE, "Dolly utilgjengelig", new IllegalStateException())));
        var request = new OpprettSoekMalRequest("Min mal", jsonMapper.createObjectNode());

        StepVerifier.create(malService.save(SoekType.TENOR, request))
                .expectErrorSatisfies(error -> assertThat(error).hasFieldOrPropertyWithValue("statusCode", SERVICE_UNAVAILABLE))
                .verify();
        StepVerifier.create(malRepository.count())
                .expectNext(0L)
                .verifyComplete();
    }

    @Test
    void shouldDeleteLegacyDevTemplatesOnlyOnceAndPreserveOtherSchemas() {
        var unrelatedTemplate = malRepository.save(template(
                "Mal i annet skjema", "other-owner", SoekMalBrukerType.AZURE)).block();
        var migrationConfiguration = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .schemas("legacy_dev_templates")
                .placeholders(Map.of("malNameIndexExpression", "lower(mal_navn)"))
                .target("1");
        assertThat(migrationConfiguration.load().migrate().migrationsExecuted).isEqualTo(1);

        var flyway = migrationConfiguration.target(MigrationVersion.LATEST).load();
        var jdbcTemplate = new JdbcTemplate(flyway.getConfiguration().getDataSource());
        jdbcTemplate.update("""
                insert into legacy_dev_templates.tenor_person_mal
                    (mal_navn, soek_kriterier, bruker_id, brukernavn, brukertype)
                values
                    ('Personlig mal', '{}', 'azure-owner', 'Testbruker', 'AZURE'),
                    ('Teammal', '{}', 'team-bruker-id-42', 'Testteam', 'TEAM'),
                    ('Gammel teammal', '{}', 'dolly-backend-dev:team-bruker-id-42', 'Testteam', 'TEAM')
                """);

        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(2);
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from legacy_dev_templates.soek_mal", Long.class)).isZero();

        var newTemplateId = jdbcTemplate.queryForObject("""
                insert into legacy_dev_templates.soek_mal
                    (mal_navn, soek_kriterier, bruker_id, brukernavn, brukertype)
                values ('Personlig mal', '{}', 'azure-owner', 'Testbruker', 'AZURE')
                returning id
                """, Long.class);
        assertThat(newTemplateId).isGreaterThan(3L);
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(jdbcTemplate.queryForObject(
                "select id from legacy_dev_templates.soek_mal", Long.class)).isEqualTo(newTemplateId);

        StepVerifier.create(malRepository.findById(unrelatedTemplate.getId()))
                .assertNext(mal -> {
                    assertThat(mal.getMalNavn()).isEqualTo("Mal i annet skjema");
                    assertThat(mal.getBrukerId()).isEqualTo("other-owner");
                })
                .verifyComplete();
    }

    private static UserInfoExtended azureUser(String userId) {
        return new UserInfoExtended(
                userId, "889640782", "issuer", "Testbruker", null, "epost", false, List.of());
    }

    private static SoekMal template(
            String malNavn,
            String brukerId,
            SoekMalBrukerType brukertype
    ) {
        return template(malNavn, brukerId, brukertype, SoekType.TENOR);
    }

    private static SoekMal template(
            String malNavn,
            String brukerId,
            SoekMalBrukerType brukertype,
            SoekType soekType
    ) {
        var now = Instant.now();
        return SoekMal.builder()
                .malNavn(malNavn)
                .soekType(soekType)
                .soekKriterier("{}")
                .brukerId(brukerId)
                .brukernavn("Testbruker")
                .brukertype(brukertype)
                .opprettet(now)
                .sistOppdatert(now)
                .build();
    }
}
