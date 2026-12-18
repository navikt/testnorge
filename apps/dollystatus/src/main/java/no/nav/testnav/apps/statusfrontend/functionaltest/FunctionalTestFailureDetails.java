package no.nav.testnav.apps.statusfrontend.functionaltest;

import lombok.experimental.UtilityClass;
import org.springframework.http.HttpRequest;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.Exceptions;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@UtilityClass
public class FunctionalTestFailureDetails {

    public static Throwable unwrap(Throwable throwable) {
        var failure = throwable;
        while (Exceptions.isRetryExhausted(failure) && nonNull(failure.getCause())) {
            failure = failure.getCause();
        }
        return failure;
    }

    public static String request(Throwable throwable) {
        if (!(unwrap(throwable) instanceof WebClientResponseException responseException)) {
            return null;
        }
        HttpRequest request = responseException.getRequest();
        if (isNull(request) || isNull(request.getURI())) {
            return null;
        }
        return request.getMethod().name() + " " + request.getURI().getPath();
    }
}
