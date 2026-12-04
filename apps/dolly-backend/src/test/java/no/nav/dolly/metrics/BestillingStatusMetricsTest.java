package no.nav.dolly.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import no.nav.dolly.repository.BestillingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BestillingStatusMetricsTest {

    @Mock
    private BestillingRepository bestillingRepository;

    private SimpleMeterRegistry registry;
    private BestillingStatusMetrics bestillingStatusMetrics;

    @BeforeEach
    void setUp() {

        registry = new SimpleMeterRegistry();
        bestillingStatusMetrics = new BestillingStatusMetrics(bestillingRepository, registry);
        ReflectionTestUtils.setField(bestillingStatusMetrics, "langvarigBestillingMinutter", 30L);
    }

    @Test
    void shouldUpdateGaugesWithCountsFromRepository() {

        when(bestillingRepository.countUnfinished()).thenReturn(Mono.just(5L));
        when(bestillingRepository.countUnfinishedNotUpdatedSince(any())).thenReturn(Mono.just(2L));

        StepVerifier.create(bestillingStatusMetrics.oppdater())
                .verifyComplete();

        assertThat(registry.get("bestillinger.paagaaende").gauge().value()).isEqualTo(5.0);
        assertThat(registry.get("bestillinger.langvarige").gauge().value()).isEqualTo(2.0);
    }

    @Test
    void shouldQueryLangvarigeWithConfiguredThreshold() {

        when(bestillingRepository.countUnfinished()).thenReturn(Mono.just(0L));
        when(bestillingRepository.countUnfinishedNotUpdatedSince(any())).thenReturn(Mono.just(0L));

        StepVerifier.create(bestillingStatusMetrics.oppdater())
                .verifyComplete();

        var grense = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(bestillingRepository).countUnfinishedNotUpdatedSince(grense.capture());
        assertThat(grense.getValue()).isCloseTo(LocalDateTime.now().minusMinutes(30), within(5, ChronoUnit.SECONDS));
    }

    @Test
    void shouldReportUnknownBeforeFirstUpdate() {

        assertThat(registry.get("bestillinger.paagaaende").gauge().value()).isNaN();
        assertThat(registry.get("bestillinger.langvarige").gauge().value()).isNaN();
    }

    @Test
    void shouldReportUnknownWhenQueryFails() {

        when(bestillingRepository.countUnfinished())
                .thenReturn(Mono.just(3L), Mono.error(new IllegalStateException("Databasefeil")));
        when(bestillingRepository.countUnfinishedNotUpdatedSince(any())).thenReturn(Mono.just(1L));

        StepVerifier.create(bestillingStatusMetrics.oppdater())
                .verifyComplete();
        StepVerifier.create(bestillingStatusMetrics.oppdater())
                .verifyComplete();

        assertThat(registry.get("bestillinger.paagaaende").gauge().value()).isNaN();
        assertThat(registry.get("bestillinger.langvarige").gauge().value()).isNaN();
    }

    @Test
    void shouldCompleteWhenQueryHangs() {

        when(bestillingRepository.countUnfinished()).thenReturn(Mono.never());
        when(bestillingRepository.countUnfinishedNotUpdatedSince(any())).thenReturn(Mono.just(1L));

        StepVerifier.withVirtualTime(() -> bestillingStatusMetrics.oppdater())
                .thenAwait(Duration.ofSeconds(30))
                .verifyComplete();

        assertThat(registry.get("bestillinger.paagaaende").gauge().value()).isNaN();
    }
}
