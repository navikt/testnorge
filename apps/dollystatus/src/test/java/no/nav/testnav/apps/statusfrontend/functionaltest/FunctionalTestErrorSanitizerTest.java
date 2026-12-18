package no.nav.testnav.apps.statusfrontend.functionaltest;

import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestResponseException;
import no.nav.testnav.apps.statusfrontend.functionaltest.exception.FunctionalTestResponseException.Reason;
import no.nav.testnav.apps.statusfrontend.functionaltest.model.FunctionalTestErrorCategory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.Exceptions;

import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

class FunctionalTestErrorSanitizerTest {

    @Test
    void shouldReturnFixedMessageWhenExceptionContainsNationalIdentityNumber() {
        var failure = new IllegalStateException("Feil for ident 12345678901");

        var error = FunctionalTestErrorSanitizer.sanitize(
                FunctionalTestErrorSanitizer.FailurePhase.CREATE,
                failure);

        assertThat(error.message())
                .isEqualTo("Testdata kunne ikke opprettes.")
                .doesNotContain("12345678901");
    }

    @Test
    void shouldIncludePhaseAndHttpStatusForServerErrors() {
        var failure = WebClientResponseException.create(
                500, "Internal Server Error", null, null, null);

        var error = FunctionalTestErrorSanitizer.sanitize(
                FunctionalTestErrorSanitizer.FailurePhase.CREATE,
                Exceptions.retryExhausted("retries", failure));

        assertThat(error.category()).isEqualTo(FunctionalTestErrorCategory.DOWNSTREAM_SERVER);
        assertThat(error.message())
                .isEqualTo("Testdata kunne ikke opprettes. Fagsystemet returnerte en teknisk feil (HTTP 500).");
    }

    @Test
    void shouldIncludePhaseForTimeouts() {
        var error = FunctionalTestErrorSanitizer.sanitize(
                FunctionalTestErrorSanitizer.FailurePhase.PREFLIGHT,
                new TimeoutException());

        assertThat(error.message())
                .isEqualTo("Forhåndskontrollen feilet. Fagsystemet svarte ikke innen tidsfristen.");
    }

    @ParameterizedTest
    @EnumSource(Reason.class)
    void shouldExposeOnlyFixedResponseFailureReasons(Reason reason) {
        var failure = new FunctionalTestResponseException(reason);
        failure.initCause(new IllegalStateException("bearer-token raw-response"));

        for (var phase : FunctionalTestErrorSanitizer.FailurePhase.values()) {
            var error = FunctionalTestErrorSanitizer.sanitize(phase, failure);

            assertThat(error.message())
                    .contains("Feilkode: " + reason.name())
                    .doesNotContain("bearer-token", "raw-response");
            assertThat(error.category()).isEqualTo(phase == FunctionalTestErrorSanitizer.FailurePhase.CLEANUP
                    ? FunctionalTestErrorCategory.CLEANUP : FunctionalTestErrorCategory.INTERNAL);
        }
    }

    @Test
    void shouldRemoveSensitiveValuesFromEveryFailurePhase() {
        var sensitiveError = new IllegalStateException(
                "03458537037 TEST TESTESEN bearer-token request-payload");

        for (var phase : FunctionalTestErrorSanitizer.FailurePhase.values()) {
            var error = FunctionalTestErrorSanitizer.sanitize(phase, sensitiveError);

            assertThat(error.message())
                    .doesNotContain(
                            "03458537037",
                            "TEST TESTESEN",
                            "bearer-token",
                            "request-payload");
        }
    }
}
