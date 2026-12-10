package no.nav.dolly.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import no.nav.dolly.AbstractDollyTest;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class MeterBinderRegistrationTest extends AbstractDollyTest {

    @Autowired
    private MeterRegistry registry;

    @Test
    void shouldBindJvmAndProcessMetricsToRegistry() {

        assertThat(registry.find("jvm.memory.used").gauges()).isNotEmpty();
        assertThat(registry.find("process.cpu.usage").gauge()).isNotNull();
        assertThat(registry.find("process.start.time").timeGauge()).isNotNull();
    }

    @Test
    void shouldCountEachErrorLogOnce() {

        var errorLogs = registry.get("logback.events").tag("level", "error").functionCounter();
        var antallFoer = errorLogs.count();

        LoggerFactory.getLogger(MeterBinderRegistrationTest.class).error("Testfeil for telling av logglinjer");

        assertThat(errorLogs.count()).isEqualTo(antallFoer + 1);
    }
}
