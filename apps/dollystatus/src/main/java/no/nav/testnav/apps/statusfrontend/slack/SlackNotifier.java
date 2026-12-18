package no.nav.testnav.apps.statusfrontend.slack;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.apps.statusfrontend.config.SlackProperties;
import no.nav.testnav.apps.statusfrontend.functionaltest.FunctionalTestResultListener;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestEnvironment;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestRunState;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestRunStatus;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestStatus;
import no.nav.testnav.libs.slack.consumer.SlackConsumer;
import no.nav.testnav.libs.slack.dto.Message;
import no.nav.testnav.libs.slack.dto.Section;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

import java.util.List;

import static java.util.Objects.isNull;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "slack", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
public class SlackNotifier implements FunctionalTestResultListener {

    private final SlackConsumer slackConsumer;
    private final SlackTransitionTracker transitionTracker;
    private final SlackProperties properties;
    private final Scheduler notificationScheduler =
            Schedulers.newBoundedElastic(1, 256, "dollystatus-slack");

    @Override
    public void onCompleted(FunctionalTestStatus status) {
        transitionTracker.update(status)
                .ifPresent(_ -> publish(redMessage(status)));
    }

    @Override
    public void onFullRunCompleted(FunctionalTestRunStatus run) {
        if (run.state() == FunctionalTestRunState.COMPLETED
                && !run.results().isEmpty()
                && run.results().stream().allMatch(SlackTransitionTracker::isSuccessful)) {
            transitionTracker.clearRecovery();
            publish(":large_green_circle: Alle dollystatus tester kjørte vellykket!");
            return;
        }
        publishRecoveryIfResolved(run);
    }

    @Override
    public void onPartialRunCompleted(FunctionalTestRunStatus run) {
        publishRecoveryIfResolved(run);
    }

    private void publishRecoveryIfResolved(FunctionalTestRunStatus run) {
        if (run.state() == FunctionalTestRunState.COMPLETED && transitionTracker.takeRecovery()) {
            publish(":large_green_circle: Alle sjekker som feilet i dollystatus, er grønne igjen.");
        }
    }

    private void publish(String text) {
        var message = Message.builder()
                .channel(properties.getChannel())
                .blocks(List.of(Section.from(text)))
                .attachments(List.of())
                .build();
        Mono.fromRunnable(() -> slackConsumer.publish(message))
                .subscribeOn(notificationScheduler)
                .subscribe(
                        _ -> {
                        },
                        exception -> log.error(
                                "Klarte ikke å sende statusvarsel til Slack: {}",
                                exception.getClass().getSimpleName()));
    }

    @PreDestroy
    void stopNotifications() {
        notificationScheduler.dispose();
    }

    private String redMessage(FunctionalTestStatus status) {
        var category = isNull(status.error())
                ? "TEKNISK_STATUS"
                : status.error().category().name();
        return ":red_circle: *%s er rød*\nFeilkategori: %s\nTid: %s\nKjøring: %s\n<%s|Åpne Dollystatus>"
                .formatted(
                        displayName(status),
                        category,
                        status.completedAt(),
                        status.runId().value(),
                        properties.getStatusPageUrl());
    }

    private static String displayName(FunctionalTestStatus status) {
        return status.environment() == FunctionalTestEnvironment.GLOBAL
                ? status.displayName().value()
                : "%s (%s)".formatted(status.displayName().value(), status.environment());
    }
}
