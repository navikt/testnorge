package no.nav.testnav.dollyfasade.provider.advice;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

class HttpExceptionAdviceTest {

    @Test
    void shouldReturnBadRequestReasonAsProblemDetail() {
        clientFor(new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Nav-Ident header is required"))
                .get().uri("/failure").exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.title").isEqualTo("Bad Request")
                .jsonPath("$.detail").isEqualTo("Nav-Ident header is required");
    }

    @Test
    void shouldPreserveLocalNotFoundStatusAndReason() {
        clientFor(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"))
                .get().uri("/failure").exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Order not found");
    }

    @Test
    void shouldPreserveExceptionResponseHeaders() {
        clientFor(new MethodNotAllowedException("POST", List.of(HttpMethod.GET)))
                .get().uri("/failure").exchange()
                .expectStatus().isEqualTo(HttpStatus.METHOD_NOT_ALLOWED)
                .expectHeader().valueEquals("Allow", "GET")
                .expectBody()
                .jsonPath("$.status").isEqualTo(405);
    }

    @Test
    void shouldHandleMissingReasonWithoutExposingCause() {
        clientFor(new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR, null,
                new IllegalStateException("Internal diagnostic information")))
                .get().uri("/failure").exchange()
                .expectStatus().is5xxServerError()
                .expectBody()
                .jsonPath("$.status").isEqualTo(500)
                .jsonPath("$.title").isEqualTo("Internal Server Error")
                .jsonPath("$.detail").doesNotExist()
                .jsonPath("$.cause").doesNotExist()
                .jsonPath("$.stackTrace").doesNotExist();
    }

    private WebTestClient clientFor(ResponseStatusException exception) {
        return WebTestClient.bindToController(new FailingController(exception))
                .controllerAdvice(new HttpExceptionAdvice(JsonMapper.builder().build()))
                .build();
    }

    @RestController
    static class FailingController {

        private final ResponseStatusException exception;

        FailingController(ResponseStatusException exception) {
            this.exception = exception;
        }

        @GetMapping("/failure")
        public Mono<Void> fail() {
            return Mono.error(exception);
        }
    }
}
