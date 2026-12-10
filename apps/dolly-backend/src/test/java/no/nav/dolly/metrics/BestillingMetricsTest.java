package no.nav.dolly.metrics;

import io.micrometer.core.instrument.MockClock;
import io.micrometer.core.instrument.simple.SimpleConfig;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import no.nav.dolly.consumer.teamkatalog.TeamkatalogConsumer;
import no.nav.dolly.consumer.teamkatalog.dto.TeamkatalogDTO;
import no.nav.dolly.domain.jpa.Bestilling;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.r2dbc.mapping.OutboundRow;
import org.springframework.data.relational.core.sql.SqlIdentifier;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BestillingMetricsTest {

    private static final SqlIdentifier TABELL = SqlIdentifier.unquoted("bestilling");
    private static final String EPOST = "ola.nordmann@nav.no";

    @Mock
    private TeamkatalogConsumer teamkatalogConsumer;

    private MockClock clock;
    private SimpleMeterRegistry registry;
    private BestillingMetrics bestillingMetrics;

    @BeforeEach
    void setUp() {

        clock = new MockClock();
        registry = new SimpleMeterRegistry(SimpleConfig.DEFAULT, clock);
        bestillingMetrics = new BestillingMetrics(registry, teamkatalogConsumer);
        ReflectionTestUtils.setField(bestillingMetrics, "langvarigBestillingMinutter", 30L);
        bestillingMetrics.registrerMaalinger();
    }

    @Test
    void shouldCountUnfinishedBestillingerUntilFerdig() {

        lagre(bestilling(1L, false));
        lagre(bestilling(2L, false));
        lagre(bestilling(1L, false));

        assertThat(gauge("bestillinger.paagaaende")).isEqualTo(2.0);

        lagre(bestilling(1L, true));

        assertThat(gauge("bestillinger.paagaaende")).isEqualTo(1.0);
    }

    @Test
    void shouldCountBestillingerRunningLongerThanThreshold() {

        lagre(bestilling(1L, false));
        clock.add(Duration.ofMinutes(20));
        lagre(bestilling(2L, false));
        lagre(bestilling(1L, false));

        assertThat(gauge("bestillinger.langvarige")).isZero();

        clock.add(Duration.ofMinutes(11));

        assertThat(gauge("bestillinger.langvarige")).isEqualTo(1.0);
        assertThat(gauge("bestillinger.paagaaende")).isEqualTo(2.0);
    }

    @Test
    void shouldCountNewBestillingForEachTeamOfAzureUser() {

        when(teamkatalogConsumer.getTeamForEpost(List.of(EPOST))).thenReturn(Flux.just(TeamkatalogDTO.builder()
                .email(EPOST)
                .teamNavn(List.of("Team Dolly", "Team PDL"))
                .build()));

        konverter(nyBestilling(bruker(BrukerType.AZURE, EPOST)));

        assertThat(teller("Team Dolly")).isEqualTo(1.0);
        assertThat(teller("Team PDL")).isEqualTo(1.0);
    }

    @Test
    void shouldCountUserWithoutTeamAsIngenTeam() {

        when(teamkatalogConsumer.getTeamForEpost(List.of(EPOST))).thenReturn(Flux.just(TeamkatalogDTO.builder()
                .email(EPOST)
                .build()));

        konverter(nyBestilling(bruker(BrukerType.AZURE, EPOST)));

        assertThat(teller(BestillingMetrics.INGEN_TEAM)).isEqualTo(1.0);
    }

    @Test
    void shouldCountAsUkjentWhenTeamkatalogFails() {

        when(teamkatalogConsumer.getTeamForEpost(List.of(EPOST))).thenReturn(Flux.just(TeamkatalogDTO.builder()
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .feilmelding("Utilgjengelig")
                .build()));

        konverter(nyBestilling(bruker(BrukerType.AZURE, EPOST)));

        assertThat(teller(BestillingMetrics.UKJENT_TEAM)).isEqualTo(1.0);
    }

    @Test
    void shouldCountAsUkjentWhenTokenAcquisitionFails() {

        when(teamkatalogConsumer.getTeamForEpost(List.of(EPOST)))
                .thenReturn(Flux.error(new IllegalStateException("Feil ved tokenhenting")));

        konverter(nyBestilling(bruker(BrukerType.AZURE, EPOST)));

        assertThat(teller(BestillingMetrics.UKJENT_TEAM)).isEqualTo(1.0);
    }

    @Test
    void shouldNotCountExistingBestillingOrNonAzureUser() {

        var eksisterende = nyBestilling(bruker(BrukerType.AZURE, EPOST));
        eksisterende.setId(1L);

        konverter(eksisterende);
        konverter(nyBestilling(bruker(BrukerType.TEAM, null)));
        konverter(nyBestilling(bruker(BrukerType.BANKID, EPOST)));
        konverter(nyBestilling(null));

        verifyNoInteractions(teamkatalogConsumer);
        assertThat(registry.find("bestillinger.opprettet").counters()).isEmpty();
    }

    private void lagre(Bestilling bestilling) {

        StepVerifier.create(bestillingMetrics.onAfterSave(bestilling, new OutboundRow(), TABELL))
                .expectNext(bestilling)
                .verifyComplete();
    }

    private void konverter(Bestilling bestilling) {

        StepVerifier.create(bestillingMetrics.onBeforeConvert(bestilling, TABELL))
                .expectNext(bestilling)
                .verifyComplete();
    }

    private double gauge(String navn) {

        return registry.get(navn).gauge().value();
    }

    private double teller(String team) {

        return registry.get("bestillinger.opprettet").tag("team", team).counter().count();
    }

    private static Bestilling bestilling(Long id, boolean ferdig) {

        return Bestilling.builder()
                .id(id)
                .ferdig(ferdig)
                .build();
    }

    private static Bestilling nyBestilling(Bruker bruker) {

        return Bestilling.builder()
                .bruker(bruker)
                .build();
    }

    private static Bruker bruker(BrukerType brukertype, String epost) {

        return Bruker.builder()
                .brukertype(brukertype)
                .epost(epost)
                .build();
    }
}
