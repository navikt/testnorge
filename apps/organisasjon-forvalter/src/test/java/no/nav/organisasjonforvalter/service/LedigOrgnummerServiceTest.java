package no.nav.organisasjonforvalter.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import no.nav.organisasjonforvalter.consumer.MiljoerServiceConsumer;
import no.nav.organisasjonforvalter.consumer.OrganisasjonOrgnummerServiceConsumer;
import no.nav.organisasjonforvalter.consumer.OrganisasjonServiceConsumer;
import no.nav.testnav.libs.dto.organisasjon.v1.OrganisasjonDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LedigOrgnummerServiceTest {

    private static final Set<String> MILJOER = Set.of("q1", "q2", "q4");

    @Mock
    private OrganisasjonOrgnummerServiceConsumer organisasjonOrgnummerServiceConsumer;

    @Mock
    private MiljoerServiceConsumer miljoerServiceConsumer;

    @Mock
    private OrganisasjonServiceConsumer organisasjonServiceConsumer;

    @InjectMocks
    private LedigOrgnummerService ledigOrgnummerService;

    @BeforeEach
    void setUp() {
        when(miljoerServiceConsumer.getOrgMiljoer()).thenReturn(Mono.just(MILJOER));
    }

    @Test
    void shouldReturnOrgnummerWhenNotFoundInAnyMiljoe() {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn("111111111");
        when(organisasjonServiceConsumer.getStatus(Set.of("111111111"), MILJOER)).thenReturn(Flux.just(Map.of()));

        assertThat(ledigOrgnummerService.hentLedigOrgnummer()).isEqualTo("111111111");
        verify(organisasjonOrgnummerServiceConsumer, times(1)).getOrgnummer();
    }

    @Test
    void shouldFetchNewOrgnummerWhenFoundInAnyMiljoe() {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn("111111111", "222222222");
        when(organisasjonServiceConsumer.getStatus(Set.of("111111111"), MILJOER))
                .thenReturn(Flux.just(Map.of("q4", funnet("111111111"))));
        when(organisasjonServiceConsumer.getStatus(Set.of("222222222"), MILJOER)).thenReturn(Flux.just(Map.of()));

        assertThat(ledigOrgnummerService.hentLedigOrgnummer()).isEqualTo("222222222");
    }

    @Test
    void shouldWarnAndReturnOrgnummerWhenQ4OppslagFails() {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn("111111111");
        when(organisasjonServiceConsumer.getStatus(Set.of("111111111"), MILJOER))
                .thenReturn(Flux.just(Map.of("q4", oppslagsfeil()), Map.of(), Map.of()));

        var logger = (Logger) LoggerFactory.getLogger(LedigOrgnummerService.class);
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        try {
            assertThat(ledigOrgnummerService.hentLedigOrgnummer()).isEqualTo("111111111");
            assertThat(appender.list).singleElement().satisfies(event -> {
                assertThat(event.getLevel()).isEqualTo(Level.WARN);
                assertThat(event.getFormattedMessage()).contains("q4").doesNotContain("111111111", "503 Service Unavailable");
            });
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    @Test
    void shouldFetchNewOrgnummerWhenQ4OppslagFailsAndOrgnummerExistsInQ2() {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn("111111111", "222222222");
        when(organisasjonServiceConsumer.getStatus(Set.of("111111111"), MILJOER))
                .thenReturn(Flux.just(Map.of("q4", oppslagsfeil()), Map.of("q2", funnet("111111111")), Map.of()));
        when(organisasjonServiceConsumer.getStatus(Set.of("222222222"), MILJOER)).thenReturn(Flux.just(Map.of()));

        assertThat(ledigOrgnummerService.hentLedigOrgnummer()).isEqualTo("222222222");
    }

    @ParameterizedTest
    @ValueSource(strings = {"q1", "q2"})
    void shouldThrowServiceUnavailableWhenRequiredOppslagFails(String miljoe) {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn("111111111");
        when(organisasjonServiceConsumer.getStatus(Set.of("111111111"), MILJOER))
                .thenReturn(Flux.just(Map.of("q4", oppslagsfeil()), Map.of(miljoe, oppslagsfeil()), Map.of()));

        assertThatThrownBy(ledigOrgnummerService::hentLedigOrgnummer)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> {
                            assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                            assertThat(exception.getReason()).endsWith("miljø " + miljoe);
                        });
    }

    @Test
    void shouldThrowInternalServerErrorWhenOrgnummerServiceReturnsNothing() {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn(null);

        assertThatThrownBy(ledigOrgnummerService::hentLedigOrgnummer)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    @Test
    void shouldThrowConflictAfterMaksForsoek() {
        when(organisasjonOrgnummerServiceConsumer.getOrgnummer()).thenReturn("111111111");
        when(organisasjonServiceConsumer.getStatus(anySet(), anySet()))
                .thenReturn(Flux.just(Map.of("q2", funnet("111111111"))));

        assertThatThrownBy(ledigOrgnummerService::hentLedigOrgnummer)
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        exception -> assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(organisasjonOrgnummerServiceConsumer, times(5)).getOrgnummer();
    }

    private static OrganisasjonDTO funnet(String orgnummer) {
        return OrganisasjonDTO.builder().orgnummer(orgnummer).build();
    }

    private static OrganisasjonDTO oppslagsfeil() {
        return OrganisasjonDTO.builder().error("503 Service Unavailable").build();
    }
}
