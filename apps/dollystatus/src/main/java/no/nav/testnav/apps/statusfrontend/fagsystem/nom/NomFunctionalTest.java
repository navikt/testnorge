package no.nav.testnav.apps.statusfrontend.fagsystem.nom;

import lombok.RequiredArgsConstructor;
import no.nav.testnav.apps.statusfrontend.config.FunctionalTestProperties.NomFunctionalTestProperties;
import no.nav.testnav.apps.statusfrontend.config.FunctionalTestProperties.PdlFunctionalTestProperties;
import no.nav.testnav.apps.statusfrontend.functionaltest.FunctionalTestDefinition;
import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestBlockedException;
import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestExistingDataException;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.CleanupExpectation;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.DisplayName;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.EmptyTestResult.Creation;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestContext;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestDescriptor;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestEnvironment;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.SystemId;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static no.nav.testnav.apps.statusfrontend.functionaltest.FunctionalTestPoller.pollUntil;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Service
@ConditionalOnProperty(prefix = "functional-test.nom", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
public class NomFunctionalTest
        implements FunctionalTestDefinition<NomFunctionalTest.Preflight, Creation, NomVerification> {

    public record Preflight(NomResourceStatus previousStatus) {
    }

    private static final FunctionalTestDescriptor DESCRIPTOR = new FunctionalTestDescriptor(
            new SystemId("nom"),
            new DisplayName("NOM"),
            Set.of(FunctionalTestEnvironment.GLOBAL),
            CleanupExpectation.TERMINATED);

    private final NomClient client;
    private final PdlFunctionalTestProperties pdlProperties;
    private final NomFunctionalTestProperties properties;
    private final Scheduler scheduler;

    @Override
    public FunctionalTestDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public boolean requiresPdl() {
        return true;
    }

    @Override
    public Mono<Preflight> preflight(FunctionalTestContext context) {
        var request = NomTestData.request(pdlProperties.getIdent(), context);
        return client.getResource(context.runId(), request)
                .flatMap(status -> status.empty() || isInactive(status, context)
                        ? Mono.just(new Preflight(status))
                        : Mono.error(new FunctionalTestExistingDataException()));
    }

    @Override
    public Mono<Void> cleanupExistingData(FunctionalTestContext context) {
        var request = NomTestData.request(pdlProperties.getIdent(), context);
        return client.getResource(context.runId(), request)
                .flatMap(status -> {
                    if (status.empty() || isInactive(status, context)) {
                        return Mono.empty();
                    }
                    if (isNull(status.resourceId()) || status.resourceId().isBlank()) {
                        return Mono.error(new IllegalStateException("NOM-ressursen mangler ID."));
                    }
                    return closeAndVerify(context, new Preflight(status), status.resourceId());
                });
    }

    @Override
    public Mono<Creation> create(FunctionalTestContext context, Preflight preflightResult) {
        var request = NomTestData.request(pdlProperties.getIdent(), context);
        return client.createResource(context.runId(), request)
                .onErrorResume(WebClientResponseException.Conflict.class,
                        conflict -> recoverCreateConflict(context, preflightResult, request, conflict))
                .thenReturn(Creation.COMPLETED);
    }

    private Mono<Void> recoverCreateConflict(
            FunctionalTestContext context,
            Preflight preflight,
            NomRequest request,
            WebClientResponseException.Conflict conflict
    ) {
        var previous = preflight.previousStatus();
        if (previous.empty() || !previous.expectedPersonPresent()
                || !isNotBlank(previous.resourceId()) || !isInactive(previous, context)) {
            return Mono.error(conflict);
        }
        return client.getResource(context.runId(), request)
                .flatMap(current -> {
                    if (!previous.equals(current)) {
                        return Mono.error(conflict);
                    }
                    return closeAndVerify(context, preflight, current.resourceId())
                            .then(Mono.defer(() -> client.createResource(context.runId(), request)));
                });
    }

    @Override
    public Mono<NomVerification> verify(
            FunctionalTestContext context,
            Preflight preflightResult,
            Creation createResult
    ) {
        return awaitStatus(context, preflightResult, true, null)
                .map(status -> new NomVerification(status.resourceId()));
    }

    @Override
    public Mono<Void> cleanup(
            FunctionalTestContext context,
            Preflight preflightResult,
            Optional<Creation> createResult,
            Optional<NomVerification> verificationResult,
            CleanupExpectation expectedEndState
    ) {
        if (verificationResult.isPresent()) {
            return closeAndVerify(context, preflightResult, verificationResult.get().resourceId());
        }
        var request = NomTestData.request(pdlProperties.getIdent(), context);
        return client.getResource(context.runId(), request)
                .flatMap(status -> {
                    if (status.empty() || isInactive(status, context)) {
                        return Mono.empty();
                    }
                    if (!matchesCreatedResource(status, request, preflightResult)) {
                        return Mono.error(new FunctionalTestBlockedException());
                    }
                    return closeAndVerify(context, preflightResult, status.resourceId());
                });
    }

    private Mono<Void> closeAndVerify(
            FunctionalTestContext context,
            Preflight preflight,
            String resourceId
    ) {
        var endDate = context.startedAt().atZone(ZoneOffset.UTC).toLocalDate().minusDays(1);
        return client.closeResource(context.runId(), endDate)
                .then(awaitStatus(context, preflight, false, resourceId))
                .then();
    }

    private static boolean isInactive(NomResourceStatus status, FunctionalTestContext context) {
        return status.closed()
                && nonNull(status.endDate())
                && status.endDate().isBefore(context.startedAt().atZone(ZoneOffset.UTC).toLocalDate());
    }

    private Mono<NomResourceStatus> awaitStatus(
            FunctionalTestContext context,
            Preflight preflight,
            boolean expectedActive,
            String expectedResourceId
    ) {
        var request = NomTestData.request(pdlProperties.getIdent(), context);
        var expectedEndDate = context.startedAt().atZone(ZoneOffset.UTC).toLocalDate().minusDays(1);
        return pollUntil(
                () -> client.getResource(context.runId(), request),
                status -> expectedActive
                        ? matchesCreatedResource(status, request, preflight)
                        : status.closed()
                        && expectedEndDate.equals(status.endDate())
                        && nonNull(expectedResourceId)
                        && expectedResourceId.equals(status.resourceId()),
                properties.getPollInterval(),
                        properties.getPollTimeout(),
                        scheduler);
    }

    private static boolean matchesCreatedResource(
            NomResourceStatus status,
            NomRequest request,
            Preflight preflight
    ) {
        var previous = preflight.previousStatus();
        var retainedStartDate = !previous.empty()
                && nonNull(previous.resourceId())
                && previous.resourceId().equals(status.resourceId())
                && nonNull(previous.startDate())
                && previous.startDate().equals(status.startDate());
        return status.expectedPersonPresent()
                && !status.closed()
                && (request.startDato().equals(status.startDate()) || retainedStartDate);
    }
}
