package no.nav.dolly.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.repository.BestillingRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static java.time.LocalDateTime.now;
import static java.util.Objects.nonNull;

@Slf4j
@Component
@Profile("prod")
public class BestillingStatusMetrics implements SmartLifecycle {

    private static final Duration FORSINKELSE_VED_OPPSTART = Duration.ofSeconds(30);
    private static final Duration OPPDATERINGSINTERVALL = Duration.ofMinutes(1);
    private static final Duration TIDSAVBRUDD = Duration.ofSeconds(30);
    private static final long UKJENT = -1;

    private final BestillingRepository bestillingRepository;
    private final AtomicLong paagaaendeBestillinger = new AtomicLong(UKJENT);
    private final AtomicLong langvarigeBestillinger = new AtomicLong(UKJENT);

    @Value("${dolly.metrics.langvarig-bestilling-minutter:30}")
    private long langvarigBestillingMinutter;

    private Disposable oppdatering;

    public BestillingStatusMetrics(BestillingRepository bestillingRepository, MeterRegistry registry) {

        this.bestillingRepository = bestillingRepository;

        Gauge.builder("bestillinger.paagaaende", paagaaendeBestillinger, BestillingStatusMetrics::tilMaaleverdi)
                .description("Antall bestillinger som ikke er ferdige")
                .register(registry);
        Gauge.builder("bestillinger.langvarige", langvarigeBestillinger, BestillingStatusMetrics::tilMaaleverdi)
                .description("Antall bestillinger som ikke er ferdige og ble startet for mer enn " + langvarigBestillingMinutter + " minutter siden")
                .register(registry);
    }

    @Override
    public void start() {

        oppdatering = Flux.interval(FORSINKELSE_VED_OPPSTART, OPPDATERINGSINTERVALL)
                .onBackpressureDrop()
                .concatMap(_ -> oppdater())
                .subscribe(_ -> {
                }, error -> log.error("Oppdatering av bestillingsmetrikker stoppet", error));
    }

    @Override
    public void stop() {

        if (nonNull(oppdatering)) {
            oppdatering.dispose();
        }
    }

    @Override
    public boolean isRunning() {

        return nonNull(oppdatering) && !oppdatering.isDisposed();
    }

    private static double tilMaaleverdi(AtomicLong antall) {

        var verdi = antall.get();
        return verdi == UKJENT ? Double.NaN : verdi;
    }

    Mono<Void> oppdater() {

        return Mono.zip(bestillingRepository.countUnfinished(),
                        bestillingRepository.countUnfinishedNotUpdatedSince(now().minusMinutes(langvarigBestillingMinutter)))
                .doOnNext(antall -> {
                    paagaaendeBestillinger.set(antall.getT1());
                    langvarigeBestillinger.set(antall.getT2());
                })
                .timeout(TIDSAVBRUDD)
                .onErrorResume(error -> {
                    log.warn("Klarte ikke å hente antall pågående bestillinger", error);
                    paagaaendeBestillinger.set(UKJENT);
                    langvarigeBestillinger.set(UKJENT);
                    return Mono.empty();
                })
                .then();
    }
}
