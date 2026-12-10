package no.nav.dolly.metrics;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.consumer.teamkatalog.TeamkatalogConsumer;
import no.nav.dolly.consumer.teamkatalog.dto.TeamkatalogDTO;
import no.nav.dolly.domain.jpa.Bestilling;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import org.reactivestreams.Publisher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.r2dbc.mapping.OutboundRow;
import org.springframework.data.r2dbc.mapping.event.AfterSaveCallback;
import org.springframework.data.r2dbc.mapping.event.BeforeConvertCallback;
import org.springframework.data.relational.core.sql.SqlIdentifier;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Slf4j
@Component
@Profile("prod")
@RequiredArgsConstructor
public class BestillingMetrics implements BeforeConvertCallback<Bestilling>, AfterSaveCallback<Bestilling> {

    static final String INGEN_TEAM = "Tilhører ikke noe team";
    static final String UKJENT_TEAM = "Ukjent";

    private final Map<Long, Long> startetPerBestilling = new ConcurrentHashMap<>();
    private final MeterRegistry registry;
    private final TeamkatalogConsumer teamkatalogConsumer;

    @Value("${dolly.metrics.langvarig-bestilling-minutter:30}")
    private long langvarigBestillingMinutter;

    @PostConstruct
    void registrerMaalinger() {

        Gauge.builder("bestillinger.paagaaende", startetPerBestilling, Map::size)
                .description("Antall bestillinger som er startet og ikke ferdige")
                .register(registry);
        Gauge.builder("bestillinger.langvarige", this, BestillingMetrics::antallLangvarige)
                .description("Antall bestillinger som ikke er ferdige og ble startet for mer enn " + langvarigBestillingMinutter + " minutter siden")
                .register(registry);
    }

    @Override
    public Publisher<Bestilling> onBeforeConvert(Bestilling bestilling, SqlIdentifier table) {

        if (isNull(bestilling.getId())) {
            tellPerTeam(bestilling.getBruker());
        }
        return Mono.just(bestilling);
    }

    @Override
    public Publisher<Bestilling> onAfterSave(Bestilling bestilling, OutboundRow outboundRow, SqlIdentifier table) {

        if (bestilling.isFerdig()) {
            startetPerBestilling.remove(bestilling.getId());
        } else {
            startetPerBestilling.putIfAbsent(bestilling.getId(), registry.config().clock().monotonicTime());
        }
        return Mono.just(bestilling);
    }

    private double antallLangvarige() {

        var grense = registry.config().clock().monotonicTime() - Duration.ofMinutes(langvarigBestillingMinutter).toNanos();
        return startetPerBestilling.values().stream()
                .filter(startet -> startet < grense)
                .count();
    }

    private void tellPerTeam(Bruker bruker) {

        if (isNull(bruker) || bruker.getBrukertype() != BrukerType.AZURE || isBlank(bruker.getEpost())) {
            return;
        }
        teamkatalogConsumer.getTeamForEpost(List.of(bruker.getEpost()))
                .next()
                .map(BestillingMetrics::tilTeamnavn)
                .defaultIfEmpty(List.of(UKJENT_TEAM))
                .onErrorResume(_ -> {
                    log.warn("Kunne ikke hente team for bestilling");
                    return Mono.just(List.of(UKJENT_TEAM));
                })
                .subscribe(teamnavn -> teamnavn.forEach(team ->
                                registry.counter("bestillinger.opprettet", "team", team).increment()),
                        error -> log.warn("Kunne ikke telle bestilling per team: {}", error.getMessage()));
    }

    private static List<String> tilTeamnavn(TeamkatalogDTO teamkatalog) {

        if (nonNull(teamkatalog.getStatus())) {
            return List.of(UKJENT_TEAM);
        }
        return teamkatalog.getTeamNavn().isEmpty() ? List.of(INGEN_TEAM) : teamkatalog.getTeamNavn();
    }
}
