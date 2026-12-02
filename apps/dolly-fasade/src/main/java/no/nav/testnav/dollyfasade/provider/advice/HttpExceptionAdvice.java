package no.nav.testnav.dollyfasade.provider.advice;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@RestControllerAdvice
public class HttpExceptionAdvice {

    @ExceptionHandler(WebClientResponseException.class)
    ResponseEntity<ProblemDetail> downstreamError(WebClientResponseException exception) {
        var problem = ProblemDetail.forStatusAndDetail(
                exception.getStatusCode(),
                "The downstream service rejected the request");

        return ResponseEntity.status(exception.getStatusCode()).body(problem);
    }
}