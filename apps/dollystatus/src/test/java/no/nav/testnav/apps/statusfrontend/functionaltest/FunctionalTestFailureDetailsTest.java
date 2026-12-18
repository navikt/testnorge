package no.nav.testnav.apps.statusfrontend.functionaltest;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.Exceptions;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FunctionalTestFailureDetailsTest {

    @Test
    void shouldDescribeRequestWithoutQueryString() {
        var failure = WebClientResponseException.create(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal Server Error",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8,
                request(HttpMethod.POST, "http://proxy/api/v1/dolly/opprettRessurs?ident=12345678901"));

        var description = FunctionalTestFailureDetails.request(Exceptions.retryExhausted("retries", failure));

        assertThat(description)
                .isEqualTo("POST /api/v1/dolly/opprettRessurs")
                .doesNotContain("12345678901");
    }

    @Test
    void shouldReturnNullWhenRequestIsUnknown() {
        var withoutRequest = WebClientResponseException.create(500, "Internal Server Error", null, null, null);

        assertThat(FunctionalTestFailureDetails.request(withoutRequest)).isNull();
        assertThat(FunctionalTestFailureDetails.request(new IllegalStateException("feil"))).isNull();
    }

    private static HttpRequest request(HttpMethod method, String uri) {
        return new HttpRequest() {
            @Override
            public HttpMethod getMethod() {
                return method;
            }

            @Override
            public URI getURI() {
                return URI.create(uri);
            }

            @Override
            public Map<String, Object> getAttributes() {
                return Map.of();
            }

            @Override
            public HttpHeaders getHeaders() {
                return HttpHeaders.EMPTY;
            }
        };
    }
}
