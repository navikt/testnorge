package no.nav.dolly.service;

import no.nav.dolly.consumer.altinn3.Altinn3TilgangServiceConsumer;
import no.nav.dolly.consumer.altinn3.dto.Altinn3TilgangDTO;
import no.nav.dolly.consumer.brukerservice.BrukerServiceConsumer;
import no.nav.dolly.config.JsonMapperConfig;
import no.nav.testnav.libs.reactivecore.config.JacksonAutoConfiguration;
import no.nav.dolly.consumer.brukerservice.dto.BrukerDTO;
import no.nav.dolly.consumer.teamkatalog.TeamkatalogConsumer;
import no.nav.dolly.consumer.teamkatalog.dto.TeamkatalogDTO;
import no.nav.dolly.domain.dto.BestillingProgressDTO;
import no.nav.dolly.domain.dto.DashboardAdferdDTO;
import no.nav.dolly.domain.dto.DashboardDollyTeamsDTO;
import no.nav.dolly.domain.dto.DashboardOrganisasjonerDTO;
import no.nav.dolly.domain.dto.DashboardTeamsDTO;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;
import no.nav.dolly.domain.projection.AdferdFragment;
import no.nav.dolly.domain.projection.BestillingerFragment;
import no.nav.dolly.domain.projection.DollyTeam2Fragment;
import no.nav.dolly.domain.projection.DollyTeamFragment;
import no.nav.dolly.domain.projection.OrganisasjonFragment;
import no.nav.dolly.domain.projection.OversiktFragment;
import no.nav.dolly.domain.projection.TeamFragment;
import no.nav.dolly.domain.resultset.BAFeilkoder;
import no.nav.dolly.repository.BestillingProgressRepository;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.BrukerRepository;
import no.nav.dolly.repository.TeamRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.r2dbc.core.RowsFetchSpec;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    private static final LocalDate DATE_1 = LocalDate.of(2024, 1, 1);
    private static final LocalDate DATE_2 = LocalDate.of(2024, 1, 2);
    private static final String INTERVAL_1 = "2024-01";
    private static final String INTERVAL_2 = "2024-02";

    @Mock
    private Altinn3TilgangServiceConsumer altinn3TilgangServiceConsumer;

    @Mock
    private BestillingProgressRepository bestillingProgressRepository;

    @Mock
    private BestillingRepository bestillingRepository;

    @Mock
    private BrukerRepository brukerRepository;

    @Mock
    private BrukerServiceConsumer brukerServiceConsumer;

    @Spy
    private JsonMapper jsonMapper = new JsonMapperConfig(new JacksonAutoConfiguration().dollyDateTimeModule()).jsonMapper();

    @Mock
    private R2dbcEntityTemplate entityTemplate;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamkatalogConsumer teamkatalogConsumer;

    @Mock
    private DatabaseClient databaseClient;

    @Mock
    private DatabaseClient.GenericExecuteSpec executeSpec;

    @Mock
    private RowsFetchSpec<BestillingProgressDTO> fetchSpec;

    @InjectMocks
    private DashboardService dashboardService;

    // ── getBestillingerStatus ────────────────────────────────────────────────

    @Test
    void shouldReturnEmptyWhenNoFragments() {
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .verifyComplete();
    }

    @Test
    void shouldSumNewPeopleForSingleDate() {
        var f1 = fragment(DATE_1, 5L, "NYBESTILLING");
        var f2 = fragment(DATE_1, 3L, "NYBESTILLING");
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.just(f1, f2));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getDato()).isEqualTo(DATE_1);
                    assertThat(dto.getAntallNyePersoner()).isEqualTo(8L);
                })
                .verifyComplete();
    }

    @Test
    void shouldCountDistinctBestillinger() {
        var f1 = fragment(DATE_1, 2L, 10L, "NYBESTILLING", null);
        var f2 = fragment(DATE_1, 3L, 10L, "NYBESTILLING", null);
        var f3 = fragment(DATE_1, 1L, 11L, "NYBESTILLING", null);
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.just(f1, f2, f3));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(dto.getAntallNyeBestillinger()).isEqualTo(2L))
                .verifyComplete();
    }

    @Test
    void shouldCountNewAndRestoredOrdersSeparatelyFromPeople() {
        var nybestilling1 = fragment(DATE_1, 4L, 10L, "NYBESTILLING", "PDLF");
        var nybestilling2 = fragment(DATE_1, 3L, 11L, "NYBESTILLING", "PDL");
        var gjenoppretting = fragment(DATE_1, 2L, 12L, "GJENOPPRETTING", "PDLF");
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01"))
                .thenReturn(Flux.just(nybestilling1, nybestilling2, gjenoppretting));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getAntallNyeBestillinger()).isEqualTo(2L);
                    assertThat(dto.getAntallGjenopprettedeBestillinger()).isEqualTo(1L);
                    assertThat(dto.getAntallNyePersoner()).isEqualTo(7L);
                    assertThat(dto.getAndelOpprettedeDollyPersoner()).isEqualTo(4L);
                    assertThat(dto.getAndelImporterteTestnorgePersoner()).isEqualTo(3L);
                })
                .verifyComplete();
    }

    @Test
    void shouldCountCreatedAndImportedPeopleForNewOrders() {
        var pdlf = fragment(DATE_1, 3L, 1L, "NYBESTILLING", "PDLF");
        var pdl = fragment(DATE_1, 2L, 2L, "NYBESTILLING", "PDL");
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.just(pdlf, pdl));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getAndelOpprettedeDollyPersoner()).isEqualTo(3L);
                    assertThat(dto.getAndelImporterteTestnorgePersoner()).isEqualTo(2L);
                })
                .verifyComplete();
    }

    @Test
    void shouldGroupFragmentsByDateIntoSeparateDtos() {
        var d1 = fragment(DATE_1, 10L, "NYBESTILLING");
        var d2 = fragment(DATE_2, 5L, "NYBESTILLING");
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.just(d1, d2));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(dto.getDato()).isEqualTo(DATE_1))
                .assertNext(dto -> assertThat(dto.getDato()).isEqualTo(DATE_2))
                .verifyComplete();
    }

    @Test
    void shouldSortBestillingerStatusByDateAscending() {
        var d1 = fragment(DATE_1, 1L, "NYBESTILLING");
        var d2 = fragment(DATE_2, 1L, "NYBESTILLING");
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.just(d1, d2));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(dto.getDato()).isEqualTo(DATE_1))
                .assertNext(dto -> assertThat(dto.getDato()).isEqualTo(DATE_2))
                .verifyComplete();
    }

    @Test
    void shouldProduceZeroCountsWhenNoMatchingStatuses() {
        var f = fragment(DATE_1, 5L, "UKJENT");
        when(bestillingRepository.findBestillingerOrderBySistOppdatert("2024-01")).thenReturn(Flux.just(f));

        StepVerifier.create(dashboardService.getBestillingerStatus(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getAntallNyeBestillinger()).isZero();
                    assertThat(dto.getAntallGjenopprettedeBestillinger()).isZero();
                    assertThat(dto.getAntallNyePersoner()).isZero();
                    assertThat(dto.getAndelOpprettedeDollyPersoner()).isZero();
                    assertThat(dto.getAndelImporterteTestnorgePersoner()).isZero();
                })
                .verifyComplete();
    }

    // ── getTeamsStatus ───────────────────────────────────────────────────────

    @Test
    void shouldReturnEmptyTeamsWhenNoFragments() {
        when(brukerRepository.findAll()).thenReturn(Flux.empty());
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert()).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getTeamsStatus())
                .verifyComplete();
    }

    @Test
    void shouldSkipBrukereWithBlankEpost() {
        var brukerUtenEpost = Bruker.builder().epost("").build();
        var brukerMedEpost = Bruker.builder().epost("user@nav.no").build();
        when(brukerRepository.findAll()).thenReturn(Flux.just(brukerUtenEpost, brukerMedEpost));
        when(teamkatalogConsumer.getTeamForEpost(List.of("user@nav.no")))
                .thenReturn(Flux.just(TeamkatalogDTO.builder()
                        .email("user@nav.no")
                        .teamNavn(List.of("Team A"))
                        .build()));
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(teamFragment(INTERVAL_1, "user@nav.no")));

        StepVerifier.create(dashboardService.getTeamsStatus())
                .assertNext(dto -> {
                    assertThat(dto.getTeams()).hasSize(1);
                    assertThat(dto.getTeams().getFirst().getTeam()).isEqualTo("Team A");
                })
                .verifyComplete();
    }

    @Test
    void shouldAssignIngenTeamWhenEmailNotInTeamkatalog() {
        var bruker = Bruker.builder().epost("orphan@nav.no").build();
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker));
        when(teamkatalogConsumer.getTeamForEpost(anyList())).thenReturn(Flux.empty());
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(teamFragment(INTERVAL_1, "orphan@nav.no")));

        StepVerifier.create(dashboardService.getTeamsStatus())
                .assertNext(dto -> {
                    assertThat(dto.getTeams()).hasSize(1);
                    assertThat(dto.getTeams().getFirst().getTeam()).isEqualTo("Tilhører ikke noe team");
                    assertThat(dto.getTeams().getFirst().getUnikeBrukere()).isEqualTo(1);
                })
                .verifyComplete();
    }

    @Test
    void shouldCountUniqueUsersPerTeam() {
        var bruker1 = Bruker.builder().epost("a@nav.no").build();
        var bruker2 = Bruker.builder().epost("b@nav.no").build();
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker1, bruker2));
        when(teamkatalogConsumer.getTeamForEpost(anyList())).thenReturn(Flux.just(
                TeamkatalogDTO.builder().email("a@nav.no").teamNavn(List.of("Team X")).build(),
                TeamkatalogDTO.builder().email("b@nav.no").teamNavn(List.of("Team X")).build()
        ));
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        teamFragment(INTERVAL_1, "a@nav.no"),
                        teamFragment(INTERVAL_1, "a@nav.no"),
                        teamFragment(INTERVAL_1, "b@nav.no")
                ));

        StepVerifier.create(dashboardService.getTeamsStatus())
                .assertNext(dto -> {
                    assertThat(dto.getTeams()).hasSize(1);
                    assertThat(dto.getTeams().getFirst().getTeam()).isEqualTo("Team X");
                    assertThat(dto.getTeams().getFirst().getUnikeBrukere()).isEqualTo(2);
                })
                .verifyComplete();
    }

    @Test
    void shouldAssignUserToMultipleTeams() {
        var bruker = Bruker.builder().epost("multi@nav.no").build();
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker));
        when(teamkatalogConsumer.getTeamForEpost(anyList())).thenReturn(Flux.just(
                TeamkatalogDTO.builder().email("multi@nav.no").teamNavn(List.of("Team A", "Team B")).build()
        ));
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(teamFragment(INTERVAL_1, "multi@nav.no")));

        StepVerifier.create(dashboardService.getTeamsStatus())
                .assertNext(dto -> {
                    var teamNames = dto.getTeams().stream().map(DashboardTeamsDTO.Entry::getTeam).toList();
                    assertThat(teamNames).containsExactlyInAnyOrder("Team A", "Team B");
                })
                .verifyComplete();
    }

    @Test
    void shouldGroupTeamFragmentsByIntervalIntoSeparateDtos() {
        when(brukerRepository.findAll()).thenReturn(Flux.empty());
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        teamFragment(INTERVAL_1, "a@nav.no"),
                        teamFragment(INTERVAL_2, "b@nav.no")
                ));

        StepVerifier.create(dashboardService.getTeamsStatus())
                .assertNext(dto -> assertThat(dto.getInterval()).isEqualTo(INTERVAL_2))
                .assertNext(dto -> assertThat(dto.getInterval()).isEqualTo(INTERVAL_1))
                .verifyComplete();
    }

    @Test
    void shouldSortTeamsStatusByIntervalDescending() {
        when(brukerRepository.findAll()).thenReturn(Flux.empty());
        when(bestillingRepository.findBestillingerForTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        teamFragment(INTERVAL_1, "x@nav.no"),
                        teamFragment(INTERVAL_2, "y@nav.no")
                ));

        var results = dashboardService.getTeamsStatus().collectList().block();
        assertThat(results).isNotNull();
        assertThat(results.get(0).getInterval()).isEqualTo(INTERVAL_2);
        assertThat(results.get(1).getInterval()).isEqualTo(INTERVAL_1);
    }

    // ── getOrganisasjonerStatus ──────────────────────────────────────────────

    @Test
    void shouldReturnEmptyOrganisasjonerWhenNoFragments() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.empty());
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.empty());
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert()).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .verifyComplete();
    }

    @Test
    void shouldResolveOrganisasjonNavnFromAltinn3Oppslag() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.just(
                Altinn3TilgangDTO.builder()
                        .organisasjonsnummer("123456789")
                        .navn("Firma AS")
                        .organisasjonsform("AS")
                        .build()
        ));
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("bruker1").organisasjonsnummer("123456789").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(organisasjonFragment(INTERVAL_1, "bruker1")));

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .assertNext(dto -> {
                    assertThat(dto.getOrganisasjoner()).hasSize(1);
                    var entry = dto.getOrganisasjoner().getFirst();
                    assertThat(entry.getOrganisasjonsnummer()).isEqualTo("123456789");
                    assertThat(entry.getNavn()).isEqualTo("Firma AS");
                    assertThat(entry.getOrganisasjonsform()).isEqualTo("AS");
                    assertThat(entry.getUnikeBrukere()).isEqualTo(1);
                })
                .verifyComplete();
    }

    @Test
    void shouldFallbackToUkjentWhenOrganisasjonNotInAltinn3() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.empty());
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("bruker1").organisasjonsnummer("999999999").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(organisasjonFragment(INTERVAL_1, "bruker1")));

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .assertNext(dto -> {
                    var entry = dto.getOrganisasjoner().getFirst();
                    assertThat(entry.getNavn()).isEqualTo("Ukjent organisasjon");
                    assertThat(entry.getOrganisasjonsform()).isEqualTo("Ukjent organisasjonsform");
                })
                .verifyComplete();
    }

    @Test
    void shouldCountUniqueUsersPerOrganisasjon() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.empty());
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("bruker1").organisasjonsnummer("111111111").build(),
                BrukerDTO.builder().id("bruker2").organisasjonsnummer("111111111").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        organisasjonFragment(INTERVAL_1, "bruker1"),
                        organisasjonFragment(INTERVAL_1, "bruker1"),
                        organisasjonFragment(INTERVAL_1, "bruker2")
                ));

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .assertNext(dto -> {
                    assertThat(dto.getTotaltUnikeBrukere()).isEqualTo(2);
                    assertThat(dto.getOrganisasjoner().getFirst().getUnikeBrukere()).isEqualTo(2);
                })
                .verifyComplete();
    }

    @Test
    void shouldGroupOrganisasjonFragmentsByIntervalIntoSeparateDtos() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.empty());
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("bruker1").organisasjonsnummer("111111111").build(),
                BrukerDTO.builder().id("bruker2").organisasjonsnummer("222222222").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        organisasjonFragment(INTERVAL_1, "bruker1"),
                        organisasjonFragment(INTERVAL_2, "bruker2")
                ));

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .assertNext(dto -> assertThat(dto.getInterval()).isEqualTo(INTERVAL_2))
                .assertNext(dto -> assertThat(dto.getInterval()).isEqualTo(INTERVAL_1))
                .verifyComplete();
    }

    @Test
    void shouldSortOrganisasjonerStatusByIntervalDescending() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.empty());
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("bruker1").organisasjonsnummer("111111111").build(),
                BrukerDTO.builder().id("bruker2").organisasjonsnummer("222222222").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        organisasjonFragment(INTERVAL_1, "bruker1"),
                        organisasjonFragment(INTERVAL_2, "bruker2")
                ));

        var results = dashboardService.getOrganisasjonerStatus().collectList().block();
        assertThat(results).isNotNull();
        assertThat(results.get(0).getInterval()).isEqualTo(INTERVAL_2);
        assertThat(results.get(1).getInterval()).isEqualTo(INTERVAL_1);
    }

    @Test
    void shouldSortOrganisasjonerByNavnAlphabetically() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.just(
                Altinn3TilgangDTO.builder().organisasjonsnummer("111").navn("Zebra AS").organisasjonsform("AS").build(),
                Altinn3TilgangDTO.builder().organisasjonsnummer("222").navn("Alpha AS").organisasjonsform("AS").build()
        ));
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("bruker1").organisasjonsnummer("111").build(),
                BrukerDTO.builder().id("bruker2").organisasjonsnummer("222").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        organisasjonFragment(INTERVAL_1, "bruker1"),
                        organisasjonFragment(INTERVAL_1, "bruker2")
                ));

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .assertNext(dto -> {
                    var names = dto.getOrganisasjoner().stream()
                            .map(DashboardOrganisasjonerDTO.Entry::getNavn)
                            .toList();
                    assertThat(names).containsExactly("Alpha AS", "Zebra AS");
                })
                .verifyComplete();
    }

    @Test
    void shouldSkipOrganisasjonFragmentsWithNoBrukerserviceMatch() {
        when(altinn3TilgangServiceConsumer.getOrganisasjoner()).thenReturn(Flux.empty());
        when(brukerServiceConsumer.getAlleBrukere()).thenReturn(Flux.just(
                BrukerDTO.builder().id("kjent").organisasjonsnummer("123456789").build()
        ));
        when(bestillingRepository.findBestillingerForOrganisasjonerOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        organisasjonFragment(INTERVAL_1, "kjent"),
                        organisasjonFragment(INTERVAL_1, "ukjent")
                ));

        StepVerifier.create(dashboardService.getOrganisasjonerStatus())
                .assertNext(dto -> {
                    assertThat(dto.getOrganisasjoner()).hasSize(1);
                    assertThat(dto.getTotaltAntallOrganisasjoner()).isEqualTo(1);
                })
                .verifyComplete();
    }

    // ── getDollyTeamsStatus ──────────────────────────────────────────────────

    @Test
    void shouldReturnEmptyDollyTeamsWhenNoFragments() {
        when(teamRepository.findAllTeamBrukere()).thenReturn(Flux.empty());
        when(bestillingRepository.findBestillingerForDollyTeamsOrderBySistOppdatert()).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getDollyTeamsStatus())
                .verifyComplete();
    }

    @Test
    void shouldParseDollyTeamInformasjonIntoNavnAndBeskrivelse() {
        when(teamRepository.findAllTeamBrukere()).thenReturn(Flux.just(
                DollyTeam2Fragment.builder().brukerid("1").antall(3L).build()
        ));
        when(bestillingRepository.findBestillingerForDollyTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(dollyTeamFragment(INTERVAL_1, "Team A", "En beskrivelse", "1")));

        StepVerifier.create(dashboardService.getDollyTeamsStatus())
                .assertNext(dto -> {
                    assertThat(dto.getTeams()).hasSize(1);
                    var entry = dto.getTeams().getFirst();
                    assertThat(entry.getNavn()).isEqualTo("Team A");
                    assertThat(entry.getBeskrivelse()).isEqualTo("En beskrivelse");
                    assertThat(entry.getAntallMedlemmer()).isEqualTo(3);
                })
                .verifyComplete();
    }

    @Test
    void shouldSumTotaltAntallMedlemmerAcrossTeams() {
        when(teamRepository.findAllTeamBrukere()).thenReturn(Flux.just(
                DollyTeam2Fragment.builder().brukerid("4").antall(4L).build(),
                DollyTeam2Fragment.builder().brukerid("6").antall(6L).build()
        ));
        when(bestillingRepository.findBestillingerForDollyTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        dollyTeamFragment(INTERVAL_1, "Team A", "Beskrivelse A", "4"),
                        dollyTeamFragment(INTERVAL_1, "Team B", "Beskrivelse B", "6")
                ));

        StepVerifier.create(dashboardService.getDollyTeamsStatus())
                .assertNext(dto -> {
                    assertThat(dto.getTotaltAntallTeams()).isEqualTo(2);
                    assertThat(dto.getTotaltAntallMedlemmer()).isEqualTo(10);
                })
                .verifyComplete();
    }

    @Test
    void shouldSortDollyTeamsByNavnAlphabetically() {
        when(teamRepository.findAllTeamBrukere()).thenReturn(Flux.just(
                DollyTeam2Fragment.builder().brukerid("1").antall(1L).build()
        ));
        when(bestillingRepository.findBestillingerForDollyTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        dollyTeamFragment(INTERVAL_1, "Zebra", "Z", "1"),
                        dollyTeamFragment(INTERVAL_1, "Alpha", "A", "1")
                ));

        StepVerifier.create(dashboardService.getDollyTeamsStatus())
                .assertNext(dto -> {
                    var names = dto.getTeams().stream().map(DashboardDollyTeamsDTO.Entry::getNavn).toList();
                    assertThat(names).containsExactly("Alpha", "Zebra");
                })
                .verifyComplete();
    }

    @Test
    void shouldGroupDollyTeamFragmentsByIntervalIntoSeparateDtos() {
        when(teamRepository.findAllTeamBrukere()).thenReturn(Flux.just(
                DollyTeam2Fragment.builder().brukerid("1").antall(1L).build()
        ));
        when(bestillingRepository.findBestillingerForDollyTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        dollyTeamFragment(INTERVAL_1, "Team A", "A", "1"),
                        dollyTeamFragment(INTERVAL_2, "Team B", "B", "1")
                ));

        StepVerifier.create(dashboardService.getDollyTeamsStatus())
                .assertNext(dto -> assertThat(dto.getInterval()).isEqualTo(INTERVAL_2))
                .assertNext(dto -> assertThat(dto.getInterval()).isEqualTo(INTERVAL_1))
                .verifyComplete();
    }

    @Test
    void shouldSortDollyTeamsStatusByIntervalDescending() {
        when(teamRepository.findAllTeamBrukere()).thenReturn(Flux.just(
                DollyTeam2Fragment.builder().brukerid("1").antall(1L).build()
        ));
        when(bestillingRepository.findBestillingerForDollyTeamsOrderBySistOppdatert())
                .thenReturn(Flux.just(
                        dollyTeamFragment(INTERVAL_1, "Team A", "A", "1"),
                        dollyTeamFragment(INTERVAL_2, "Team B", "B", "1")
                ));

        var results = dashboardService.getDollyTeamsStatus().collectList().block();
        assertThat(results).isNotNull();
        assertThat(results.get(0).getInterval()).isEqualTo(INTERVAL_2);
        assertThat(results.get(1).getInterval()).isEqualTo(INTERVAL_1);
    }

    // ── getFeilstatusSummert ─────────────────────────────────────────────────

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void shouldReturnEmptyFeilstatusSummertWhenNoStatusColumns() {
        when(bestillingProgressRepository.findStatusColumns()).thenReturn(Flux.empty());
        when(entityTemplate.getDatabaseClient()).thenReturn(databaseClient);
        when(databaseClient.sql(anyString())).thenReturn(executeSpec);
        when(executeSpec.bind(anyString(), any())).thenReturn(executeSpec);
        doReturn(fetchSpec).when(executeSpec).map((BiFunction) any());
        when(fetchSpec.all()).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getFeilstatusSummert(2024, Month.JANUARY))
                .verifyComplete();
    }

    @Test
    void shouldRenameStatusKeyToFeilKey() {
        var dto = BestillingProgressDTO.builder()
                .bestillingDato(DATE_1)
                .pdlForvalterStatus("FEIL: noe gikk galt")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusSummert(2024, Month.JANUARY))
                .assertNext(json -> {
                    assertThat(json.has("pdlForvalterFeil")).isTrue();
                    assertThat(json.has("pdlForvalterStatus")).isFalse();
                })
                .verifyComplete();
    }

    @Test
    void shouldRenameFeilKeyToAndreFeil() {
        var dto = BestillingProgressDTO.builder()
                .bestillingDato(DATE_1)
                .feil("FEIL: generell feil")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusSummert(2024, Month.JANUARY))
                .assertNext(json -> {
                    assertThat(json.has("andreFeil")).isTrue();
                    assertThat(json.has("feil")).isFalse();
                })
                .verifyComplete();
    }

    @Test
    void shouldCountFeilOccurrencesPerDay() {
        var dto1 = BestillingProgressDTO.builder().bestillingDato(DATE_1).aaregStatus("FEIL: første").build();
        var dto2 = BestillingProgressDTO.builder().bestillingDato(DATE_1).aaregStatus("FEIL: andre").build();
        setupFeilStatusMocks(Flux.just(dto1, dto2));

        StepVerifier.create(dashboardService.getFeilstatusSummert(2024, Month.JANUARY))
                .assertNext(json -> assertThat(json.get("aaregFeil").intValue()).isEqualTo(2))
                .verifyComplete();
    }

    @Test
    void shouldEmitOneJsonNodePerDistinctDateInAscendingOrder() {
        var dto1 = BestillingProgressDTO.builder().bestillingDato(DATE_1).aaregStatus("FEIL: dag 1").build();
        var dto2 = BestillingProgressDTO.builder().bestillingDato(DATE_2).krrstubStatus("FEIL: dag 2").build();
        setupFeilStatusMocks(Flux.just(dto1, dto2));

        StepVerifier.create(dashboardService.getFeilstatusSummert(2024, Month.JANUARY))
                .assertNext(json -> assertThat(json.has("aaregFeil")).isTrue())
                .assertNext(json -> assertThat(json.has("krrstubFeil")).isTrue())
                .verifyComplete();
    }

    @Test
    void shouldNotEmitFeilKeysWhenAllStatusesAreOk() {
        var dto = BestillingProgressDTO.builder()
                .bestillingDato(DATE_1)
                .aaregStatus("OK")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusSummert(2024, Month.JANUARY))
                .assertNext(json -> {
                    assertThat(json.has("aaregFeil")).isFalse();
                    assertThat(json.has("andreFeil")).isFalse();
                })
                .verifyComplete();
    }

    // ── getPerioderOversikt ──────────────────────────────────────────────────

    @Test
    void shouldReturnEmptyPerioderWhenNoIntervals() {
        when(bestillingRepository.findByAvailIntervals()).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getPerioderOversikt())
                .verifyComplete();
    }

    @Test
    void shouldParseAarManedIntoAarAndMaaned() {
        when(bestillingRepository.findByAvailIntervals()).thenReturn(Flux.just(
                oversiktFragment("2024-03", 10L, "NYBESTILLING")
        ));

        StepVerifier.create(dashboardService.getPerioderOversikt())
                .assertNext(dto -> {
                    assertThat(dto.getAarManed()).isEqualTo("2024-03");
                    assertThat(dto.getAar()).isEqualTo(2024);
                    assertThat(dto.getMaaned()).isEqualTo(Month.MARCH);
                })
                .verifyComplete();
    }

    @Test
    void shouldSumTotaltAntallPersonerForSamePeriod() {
        when(bestillingRepository.findByAvailIntervals()).thenReturn(Flux.just(
                oversiktFragment("2024-01", 5L, "NYBESTILLING"),
                oversiktFragment("2024-01", 3L, "GJENOPPRETTING")
        ));

        StepVerifier.create(dashboardService.getPerioderOversikt())
                .assertNext(dto -> assertThat(dto.getTotaltAntallPersoner()).isEqualTo(8))
                .verifyComplete();
    }

    @Test
    void shouldSumNyeAndGjenopprettedeByGjenopprettstatus() {
        when(bestillingRepository.findByAvailIntervals()).thenReturn(Flux.just(
                oversiktFragment("2024-01", 4L, "NYBESTILLING"),
                oversiktFragment("2024-01", 2L, "GJENOPPRETTING"),
                oversiktFragment("2024-01", 1L, "UKJENT")
        ));

        StepVerifier.create(dashboardService.getPerioderOversikt())
                .assertNext(dto -> {
                    assertThat(dto.getNye()).isEqualTo(4);
                    assertThat(dto.getGjenopprettede()).isEqualTo(2);
                })
                .verifyComplete();
    }

    @Test
    void shouldSortPerioderOversiktByAarManedDescending() {
        when(bestillingRepository.findByAvailIntervals()).thenReturn(Flux.just(
                oversiktFragment("2024-01", 1L, "NYBESTILLING"),
                oversiktFragment("2024-02", 1L, "NYBESTILLING")
        ));

        StepVerifier.create(dashboardService.getPerioderOversikt())
                .assertNext(dto -> assertThat(dto.getAarManed()).isEqualTo("2024-02"))
                .assertNext(dto -> assertThat(dto.getAarManed()).isEqualTo("2024-01"))
                .verifyComplete();
    }

    // ── getFeilstatusDetaljert ───────────────────────────────────────────────

    @Test
    void shouldReturnEmptyFeilstatusDetaljertWhenNoRows() {
        setupFeilStatusMocks(Flux.empty());

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .verifyComplete();
    }

    @Test
    void shouldKeepIdentitetsfeltInFeilstatusDetaljert() {
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .bestillingId(42L)
                .aaregStatus("FEIL: noe gikk galt")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> {
                    assertThat(json.get("ident").asString()).isEqualTo("12345678901");
                    assertThat(json.get("bestillingId").asLong()).isEqualTo(42L);
                    assertThat(json.get("aaregStatus").asString()).isEqualTo("FEIL: noe gikk galt");
                })
                .verifyComplete();
    }

    @Test
    void shouldOmitStatusesWithoutFeilInFeilstatusDetaljert() {
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .aaregStatus("OK")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> assertThat(json.has("aaregStatus")).isFalse())
                .verifyComplete();
    }

    @Test
    void shouldMapMasterToTypeInFeilstatusDetaljert() {
        var navIdent = BestillingProgressDTO.builder()
                .ident("12345678901")
                .master(Identmaster.PDLF)
                .aaregStatus("FEIL")
                .build();
        var testnorgeIdent = BestillingProgressDTO.builder()
                .ident("12345678902")
                .master(Identmaster.PDL)
                .aaregStatus("FEIL")
                .build();
        setupFeilStatusMocks(Flux.just(navIdent, testnorgeIdent));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> assertThat(json.get("type").asString()).isEqualTo("Nav-ident"))
                .assertNext(json -> assertThat(json.get("type").asString()).isEqualTo("Testnorge-ident"))
                .verifyComplete();
    }

    @Test
    void shouldParseEmbeddedJsonInFeilstatusDetaljert() {
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .aaregStatus("{\"melding\":\"feil i arbeidsforhold\"}")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> assertThat(json.get("aaregStatus").get("melding").asString())
                        .isEqualTo("feil i arbeidsforhold"))
                .verifyComplete();
    }

    @Test
    void shouldExpandAaregKodeToBeskrivelseInFeilstatusDetaljert() {
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .aaregStatus("FEIL: BA10")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> assertThat(json.get("aaregStatus").asString())
                        .isEqualTo("FEIL: " + BAFeilkoder.BA10.getBeskrivelse()))
                .verifyComplete();
    }

    // ── getAdferd ────────────────────────────────────────────────────────────

    @Test
    void shouldReturnEmptyAdferdWhenNoFragments() {
        when(bestillingRepository.findByBestKriterier(INTERVAL_1)).thenReturn(Flux.empty());

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .verifyComplete();
    }

    @Test
    void shouldCountFagsystemWithoutDetaljerWhenNoDecodingApplies() {
        stubAdferd(adferdFragment(DATE_1, "{\"krrstub\":{}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getDato()).isEqualTo(DATE_1);
                    var entry = kriterium(dto, "Krrstub");
                    assertThat(entry.getAntall()).isEqualTo(1);
                    assertThat(entry.getDetaljer()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void shouldUseAntallFromFragmentAsWeight() {
        stubAdferd(adferdFragment(DATE_1, "{\"krrstub\":{}}", 7));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Krrstub").getAntall()).isEqualTo(7))
                .verifyComplete();
    }

    @Test
    void shouldSumAntallAcrossBestillingerWithSameFagsystem() {
        stubAdferd(adferdFragment(DATE_1, "{\"krrstub\":{}}", 2),
                adferdFragment(DATE_1, "{\"krrstub\":{}}", 3));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Krrstub").getAntall()).isEqualTo(5))
                .verifyComplete();
    }

    @Test
    void shouldUseUnspecifiedForEmptyListFields() {
        stubAdferd(adferdFragment(DATE_1, "{\"aareg\":[]}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getKriterier()).hasSize(1);
                    assertThat(dto.getKriterier().getFirst().getFagsystem()).isEqualTo("Uspesifisert");
                    assertThat(dto.getKriterier().getFirst().getAntall()).isEqualTo(1);
                    assertThat(dto.getKriterier().getFirst().getDetaljer()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void shouldCountUnreadableBestKriterierAsUnspecified() {
        stubAdferd(adferdFragment(DATE_1,
                        "{\"pdldata\":{\"person\":{\"foedselsdato\":[{\"foedselsdato\":\"+12345-12-12T00:00:00\"}]}}}", 2),
                adferdFragment(DATE_1, "{\"krrstub\":{}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getAntallNyePersoner()).isEqualTo(3);
                    assertThat(kriterium(dto, "Uspesifisert").getAntall()).isEqualTo(2);
                    assertThat(kriterium(dto, "Krrstub").getAntall()).isEqualTo(1);
                })
                .verifyComplete();
    }

    @Test
    void shouldCountBestKriterierWithLegacyStructureAsUnspecified() {
        stubAdferd(adferdFragment(DATE_1,
                        "{\"pdldata\":{\"person\":null},\"histark\":[{\"dokumenter\":[{\"tittel\":\"dokument.pdf\"}]}]}", 1),
                adferdFragment(DATE_1, "{\"krrstub\":{}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(kriterium(dto, "Uspesifisert").getAntall()).isEqualTo(1);
                    assertThat(kriterium(dto, "Krrstub").getAntall()).isEqualTo(1);
                })
                .verifyComplete();
    }

    @Test
    void shouldGroupAdferdFragmentsByDateIntoSeparateDtos() {
        stubAdferd(adferdFragment(DATE_1, "{\"krrstub\":{}}", 1),
                adferdFragment(DATE_2, "{\"krrstub\":{}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void shouldSortAdferdByDateAscending() {
        stubAdferd(adferdFragment(DATE_2, "{\"krrstub\":{}}", 1),
                adferdFragment(DATE_1, "{\"krrstub\":{}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(dto.getDato()).isEqualTo(DATE_1))
                .assertNext(dto -> assertThat(dto.getDato()).isEqualTo(DATE_2))
                .verifyComplete();
    }

    @Test
    void shouldIncludeOrderAndPersonCountsInAdferdSummary() {
        stubAdferd(
                adferdFragment(1L, DATE_1, "{\"krrstub\":{}}", 5, 2),
                adferdFragment(1L, DATE_1, "{\"krrstub\":{}}", 5, 2),
                adferdFragment(2L, DATE_1, "{\"krrstub\":{}}", 3, 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    assertThat(dto.getAntallNyeBestillinger()).isEqualTo(2L);
                    assertThat(dto.getAntallNyePersoner()).isEqualTo(13);
                    assertThat(dto.getAndelOpprettedeDollyPersoner()).isEqualTo(8);
                    assertThat(dto.getAndelImporterteTestnorgePersoner()).isEqualTo(5);
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodeAaregWithAntallArbeidsforhold() {
        stubAdferd(adferdFragment(DATE_1, "{\"aareg\":[{},{}]}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Aareg").getDetaljer())
                        .containsEntry("Antall arbeidsforhold", 2))
                .verifyComplete();
    }

    @Test
    void shouldDecodeAntallForListBasedFagsystem() {
        stubAdferd(adferdFragment(DATE_1, "{\"dokarkiv\":[{}]}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Dokarkiv").getDetaljer())
                        .containsEntry("Array-størrelse/antall", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodeNorskBankkonto() {
        stubAdferd(adferdFragment(DATE_1, "{\"bankkonto\":{\"norskBankkonto\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    var detaljer = kriterium(dto, "Bankkonto").getDetaljer();
                    assertThat(detaljer).containsEntry("NorskBankkonto-true", 1);
                    assertThat(detaljer).doesNotContainKey("UtenlandskBankkonto-true");
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodeUtenlandskBankkonto() {
        stubAdferd(adferdFragment(DATE_1, "{\"bankkonto\":{\"utenlandskBankkonto\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    var detaljer = kriterium(dto, "Bankkonto").getDetaljer();
                    assertThat(detaljer).containsEntry("UtenlandskBankkonto-true", 1);
                    assertThat(detaljer).doesNotContainKey("NorskBankkonto-true");
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodeBothNorskAndUtenlandskBankkonto() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"bankkonto\":{\"norskBankkonto\":{},\"utenlandskBankkonto\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Bankkonto").getDetaljer())
                        .containsEntry("NorskBankkonto-true", 1)
                        .containsEntry("UtenlandskBankkonto-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodeArenaBrukertype() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"arenaforvalter\":{\"arenaBrukertype\":\"MED_SERVICEBEHOV\"}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Arena").getDetaljer())
                        .containsEntry("ArenaBrukertype-MED_SERVICEBEHOV", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodePensjonAlderspensjon() {
        stubAdferd(adferdFragment(DATE_1, "{\"pensjonforvalter\":{\"alderspensjon\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Pensjon").getDetaljer())
                        .containsEntry("Alderspensjon-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodePdlOpprettNyPersonSyntetisk() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pdldata\":{\"opprettNyPerson\":{\"syntetisk\":true}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "PdlData").getDetaljer())
                        .containsEntry("Syntetisk-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldAggregateCategoricalDetailsAcrossWeightedRows() {
        stubAdferd(
                adferdFragment(DATE_1, "{\"pdldata\":{\"opprettNyPerson\":{\"syntetisk\":true}}}", 2),
                adferdFragment(DATE_1, "{\"pdldata\":{\"opprettNyPerson\":{\"syntetisk\":true}}}", 3));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    var pdlData = kriterium(dto, "PdlData");
                    assertThat(pdlData.getAntall()).isEqualTo(5);
                    assertThat(pdlData.getDetaljer()).containsEntry("Syntetisk-true", 5);
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodePdlOpprettNyPersonId2032() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pdldata\":{\"opprettNyPerson\":{\"id2032\":true}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    var detaljer = kriterium(dto, "PdlData").getDetaljer();
                    assertThat(detaljer).containsEntry("Id2032-true", 1);
                    assertThat(detaljer).doesNotContainKey("Syntetisk-true");
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodePdlAsLeggTilEndreWhenNoOpprettNyPerson() {
        stubAdferd(adferdFragment(DATE_1, "{\"pdldata\":{\"person\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "PdlData").getDetaljer())
                        .containsEntry("Legg-til/endre-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodePdlPersonOpplysningerWithCount() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pdldata\":{\"person\":{\"navn\":[{},{}]}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "PdlData").getDetaljer())
                        .containsEntry("Navn", 2))
                .verifyComplete();
    }

    @Test
    void shouldGroupFagsystemerWithDifferentDetaljer() {
        stubAdferd(adferdFragment(DATE_1, "{\"aareg\":[{}]}", 1),
                adferdFragment(DATE_1, "{\"aareg\":[{},{}]}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto ->
                    assertThat(dto.getKriterier())
                            .filteredOn(entry -> "Aareg".equals(entry.getFagsystem()))
                            .singleElement()
                            .satisfies(entry -> {
                                assertThat(entry.getAntall()).isEqualTo(2);
                                assertThat(entry.getDetaljer()).containsEntry("Antall arbeidsforhold", 3);
                            }))
                .verifyComplete();
    }

    @Test
    void shouldDecodeArenaAapAap115AndDagpenger() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"arenaforvalter\":{\"aap\":[{}],\"aap115\":[{}],\"dagpenger\":[{}]}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Arena").getDetaljer())
                        .containsEntry("AAP-true", 1)
                        .containsEntry("AAP115-true", 1)
                        .containsEntry("Dagpenger-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldIgnoreEmptyArenaLists() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"arenaforvalter\":{\"arenaBrukertype\":\"MED_SERVICEBEHOV\"}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Arena").getDetaljer())
                        .doesNotContainKeys("AAP-true", "AAP115-true", "Dagpenger-true"))
                .verifyComplete();
    }

    @Test
    void shouldDecodeArenaKvalifiseringsgruppe() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"arenaforvalter\":{\"kvalifiseringsgruppe\":\"IKVAL\"}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Arena").getDetaljer())
                        .containsEntry("Kvalifiseringsgruppe-IKVAL", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodePdlFoedtFoer() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pdldata\":{\"opprettNyPerson\":{\"foedtFoer\":\"2000-01-01T00:00:00\"}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    var detaljer = kriterium(dto, "PdlData").getDetaljer();
                    assertThat(detaljer).containsEntry("FødtFør-true", 1);
                    assertThat(detaljer).doesNotContainKeys("FødtEtter-true", "Alder-true");
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodePdlAlderAndFoedtEtter() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pdldata\":{\"opprettNyPerson\":{\"alder\":42,\"foedtEtter\":\"1980-01-01T00:00:00\"}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> {
                    var detaljer = kriterium(dto, "PdlData").getDetaljer();
                    assertThat(detaljer).containsEntry("Alder-true", 1);
                    assertThat(detaljer).containsEntry("FødtEtter-true", 1);
                    assertThat(detaljer).doesNotContainKey("FødtFør-true");
                })
                .verifyComplete();
    }

    @Test
    void shouldDecodePensjonInntektAndGenerertInntekt() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pensjonforvalter\":{\"inntekt\":{},\"generertInntekt\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Pensjon").getDetaljer())
                        .containsEntry("PoppInntekt-true", 1)
                        .containsEntry("PoppSpesifisertInntekt-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodePensjonUforetrygdAndAfpOffentlig() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pensjonforvalter\":{\"uforetrygd\":{},\"afpOffentlig\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Pensjon").getDetaljer())
                        .containsEntry("Uforetrygd-true", 1)
                        .containsEntry("AfpOffentlig-true", 1))
                .verifyComplete();
    }

    @Test
    void shouldDecodePensjonAvtalerAndTjenestepensjonWithCounts() {
        stubAdferd(adferdFragment(DATE_1,
                "{\"pensjonforvalter\":{\"pensjonsavtale\":[{},{}],\"tp\":[{}]}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Pensjon").getDetaljer())
                        .containsEntry("Pensjonsavtale", 2)
                        .containsEntry("Tjenestepensjon", 1))
                .verifyComplete();
    }

    @Test
    void shouldIgnoreEmptyPensjonLists() {
        stubAdferd(adferdFragment(DATE_1, "{\"pensjonforvalter\":{\"alderspensjon\":{}}}", 1));

        StepVerifier.create(dashboardService.getAdferd(2024, Month.JANUARY))
                .assertNext(dto -> assertThat(kriterium(dto, "Pensjon").getDetaljer())
                        .doesNotContainKeys("Pensjonsavtale", "Tjenestepensjon"))
                .verifyComplete();
    }

    @Test
    void shouldKeepOnlyHendelserWithErrorInPdlOrdreStatus() {
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .pdlOrdreStatus(ordreStatusJson("[]"))
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> {
                    var hendelser = json.get("pdlOrdreStatus").get("hovedperson")
                            .get("ordrer").get(0).get("hendelser");
                    assertThat(hendelser.size()).isEqualTo(1);
                    assertThat(hendelser.get(0).get("id").asInt()).isEqualTo(1);
                    assertThat(hendelser.get(0).get("error").asString()).isEqualTo("feilet i PDL");
                })
                .verifyComplete();
    }

    @Test
    void shouldRemoveRelasjonerWithoutErrorInPdlOrdreStatus() {
        var relasjonUtenFeil = "[{\"ident\":\"12345678902\",\"ordrer\":[{\"ident\":\"12345678902\"," +
                "\"infoElement\":\"PDL_DOEDSFALL\",\"hendelser\":[{\"id\":9,\"status\":\"OK\"}]}]}]";
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .pdlOrdreStatus(ordreStatusJson(relasjonUtenFeil))
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> assertThat(json.get("pdlOrdreStatus").get("relasjoner").isEmpty())
                        .isTrue())
                .verifyComplete();
    }

    @Test
    void shouldKeepRelasjonerWithErrorInPdlOrdreStatus() {
        var relasjonMedFeil = "[{\"ident\":\"12345678902\",\"ordrer\":[{\"ident\":\"12345678902\"," +
                "\"infoElement\":\"PDL_DOEDSFALL\",\"hendelser\":[{\"id\":9,\"status\":\"FEIL\"," +
                "\"error\":\"relasjon feilet\"}]}]}]";
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .pdlOrdreStatus(ordreStatusJson(relasjonMedFeil))
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> {
                    var relasjoner = json.get("pdlOrdreStatus").get("relasjoner");
                    assertThat(relasjoner.size()).isEqualTo(1);
                    assertThat(relasjoner.get(0).get("ident").asString()).isEqualTo("12345678902");
                })
                .verifyComplete();
    }

    @Test
    void shouldKeepStatusAsTextWhenJsonIsInvalid() {
        var dto = BestillingProgressDTO.builder()
                .ident("12345678901")
                .aaregStatus("{feil, men ikke gyldig json")
                .build();
        setupFeilStatusMocks(Flux.just(dto));

        StepVerifier.create(dashboardService.getFeilstatusDetaljert(2024, Month.JANUARY, 1))
                .assertNext(json -> assertThat(json.get("aaregStatus").asString())
                        .isEqualTo("{feil, men ikke gyldig json"))
                .verifyComplete();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private static String ordreStatusJson(String relasjoner) {
        return "{\"hovedperson\":{\"ident\":\"12345678901\",\"ordrer\":[{" +
                "\"ident\":\"12345678901\",\"infoElement\":\"PDL_BOSTEDADRESSE\",\"hendelser\":[" +
                "{\"id\":1,\"status\":\"FEIL\",\"error\":\"feilet i PDL\"}," +
                "{\"id\":2,\"status\":\"OK\"}]}]}," +
                "\"relasjoner\":" + relasjoner + "}";
    }

    private void stubAdferd(AdferdFragment... fragments) {
        when(bestillingRepository.findByBestKriterier(INTERVAL_1)).thenReturn(Flux.just(fragments));
    }

    private static AdferdFragment adferdFragment(LocalDate dato, String bestkriterier, Integer antall) {
        return AdferdFragment.builder()
                .dato(dato)
                .bestkriterier(bestkriterier)
                .antall(antall)
                .antalltestnorge(0)
                .build();
    }

    private static AdferdFragment adferdFragment(
            Long id, LocalDate dato, String bestkriterier, Integer antall, Integer antalltestnorge) {
        return AdferdFragment.builder()
                .id(id)
                .dato(dato)
                .bestkriterier(bestkriterier)
                .antall(antall)
                .antalltestnorge(antalltestnorge)
                .build();
    }

    private static DashboardAdferdDTO.Entry kriterium(DashboardAdferdDTO dto, String fagsystem) {
        return dto.getKriterier().stream()
                .filter(entry -> fagsystem.equals(entry.getFagsystem()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Fant ikke fagsystem " + fagsystem +
                                                      " i " + dto.getKriterier()));
    }

    private static BestillingerFragment fragment(LocalDate dato, Long personer,
                                                  String gjenopprettstatus) {
        return fragment(dato, personer, 1L, gjenopprettstatus, null);
    }

    private static BestillingerFragment fragment(LocalDate dato, Long personer,
                                                  Long bestillingid,
                                                  String gjenopprettstatus,
                                                  String master) {
        return BestillingerFragment.builder()
                .dato(dato)
                .personer(personer)
                .bestillingid(bestillingid)
                .gjenopprettstatus(gjenopprettstatus)
                .master(master)
                .build();
    }

    private static TeamFragment teamFragment(String interval, String epost) {
        return TeamFragment.builder()
                .interval(interval)
                .epost(epost)
                .build();
    }

    private static OrganisasjonFragment organisasjonFragment(String interval, String brukerid) {
        return OrganisasjonFragment.builder()
                .interval(interval)
                .brukerid(brukerid)
                .build();
    }

    private static DollyTeamFragment dollyTeamFragment(String interval, String navn, String beskrivelse, String brukerid) {
        return DollyTeamFragment.builder()
                .interval(interval)
                .informasjon(navn + "|" + beskrivelse + "|" + brukerid)
                .build();
    }

    private static OversiktFragment oversiktFragment(String maaned, Long antall, String gjenopprettstatus) {
        return OversiktFragment.builder()
                .maaned(maaned)
                .antall(antall)
                .gjenopprettstatus(gjenopprettstatus)
                .build();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void setupFeilStatusMocks(Flux<BestillingProgressDTO> dtos) {
        when(bestillingProgressRepository.findStatusColumns())
                .thenReturn(Flux.just("aareg_status", "krrstub_status", "pdl_forvalter_status", "feil"));
        when(entityTemplate.getDatabaseClient()).thenReturn(databaseClient);
        when(databaseClient.sql(anyString())).thenReturn(executeSpec);
        when(executeSpec.bind(anyString(), any())).thenReturn(executeSpec);
        doReturn(fetchSpec).when(executeSpec).map((BiFunction) any());
        when(fetchSpec.all()).thenReturn(dtos);
    }
}
