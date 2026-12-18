package no.nav.testnav.apps.statusfrontend.functionaltest;

import lombok.experimental.UtilityClass;
import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestBlockedException;
import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestResponseException;
import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestVerificationTimeoutException;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestError;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.concurrent.TimeoutException;

import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.AUTHENTICATION;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.CLEANUP;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.DOWNSTREAM_CLIENT;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.DOWNSTREAM_SERVER;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.EXISTING_DATA;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.INTERNAL;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.NETWORK;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.TIMEOUT;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.VALIDATION;
import static no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory.VERIFICATION_TIMEOUT;

@UtilityClass
class FunctionalTestErrorSanitizer {

    private static FunctionalTestError sanitizeResponse(FailurePhase phase, int statusCode) {
        if (statusCode == HttpStatus.UNAUTHORIZED.value() || statusCode == HttpStatus.FORBIDDEN.value()) {
            return new FunctionalTestError(AUTHENTICATION,
                    withPhase(phase, "Fagsystemet avviste tjenestetilgangen (HTTP %d).".formatted(statusCode)));
        }
        if (statusCode >= 500) {
            return new FunctionalTestError(DOWNSTREAM_SERVER,
                    withPhase(phase, "Fagsystemet returnerte en teknisk feil (HTTP %d).".formatted(statusCode)));
        }
        return new FunctionalTestError(DOWNSTREAM_CLIENT,
                withPhase(phase, "Fagsystemet avviste forespørselen (HTTP %d).".formatted(statusCode)));
    }

    private static String withPhase(FailurePhase phase, String message) {
        return messageFor(phase) + " " + message;
    }

    private static String messageFor(FailurePhase phase) {
        return switch (phase) {
            case PREFLIGHT -> "Forhåndskontrollen feilet.";
            case CREATE -> "Testdata kunne ikke opprettes.";
            case VERIFY -> "Testdata kunne ikke verifiseres.";
            case CLEANUP -> "Testdata kunne ikke ryddes opp.";
        };
    }

    enum FailurePhase {
        PREFLIGHT,
        CREATE,
        VERIFY,
        CLEANUP
    }

    static FunctionalTestError sanitize(FailurePhase phase, Throwable originalThrowable) {
        var throwable = FunctionalTestFailureDetails.unwrap(originalThrowable);
        if (throwable instanceof FunctionalTestResponseException responseException) {
            return new FunctionalTestError(
                    phase == FailurePhase.CLEANUP ? CLEANUP : INTERNAL,
                    messageFor(phase) + " Feilkode: " + responseException.getReason().name() + ".");
        }
        if (phase == FailurePhase.CLEANUP) {
            return new FunctionalTestError(CLEANUP, "Testdata kunne ikke ryddes opp.");
        }
        if (throwable instanceof FunctionalTestBlockedException) {
            return new FunctionalTestError(EXISTING_DATA, "Eksisterende data hindrer en trygg testkjøring.");
        }
        if (phase == FailurePhase.VERIFY
                && (throwable instanceof FunctionalTestVerificationTimeoutException
                || throwable instanceof TimeoutException)) {
            return new FunctionalTestError(
                    VERIFICATION_TIMEOUT,
                    "Verifiseringen ble ikke ferdig innen tidsfristen.");
        }
        if (throwable instanceof TimeoutException) {
            return new FunctionalTestError(TIMEOUT, withPhase(phase, "Fagsystemet svarte ikke innen tidsfristen."));
        }
        if (throwable instanceof WebClientRequestException) {
            return new FunctionalTestError(NETWORK, withPhase(phase, "Fagsystemet kunne ikke nås."));
        }
        if (throwable instanceof WebClientResponseException responseException) {
            return sanitizeResponse(phase, responseException.getStatusCode().value());
        }
        if (throwable instanceof IllegalArgumentException) {
            return new FunctionalTestError(VALIDATION, withPhase(phase, "Testdata ble avvist av valideringen."));
        }
        return new FunctionalTestError(INTERNAL, messageFor(phase));
    }
}
