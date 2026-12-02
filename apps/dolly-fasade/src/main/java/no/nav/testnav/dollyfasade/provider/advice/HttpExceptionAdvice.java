package no.nav.testnav.dollyfasade.provider.advice;

import io.netty.channel.ConnectTimeoutException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.SocketTimeoutException;
import java.util.concurrent.TimeoutException;

import static java.util.Objects.nonNull;

@Slf4j
@RestControllerAdvice
public class HttpExceptionAdvice {

    @ExceptionHandler(WebClientResponseException.class)
    ResponseEntity<ProblemDetail> downstreamError(
            WebClientResponseException exception) {

        if (exception.getStatusCode().is5xxServerError()) {
            return errorResponse(
                    exception,
                    HttpStatus.BAD_GATEWAY,
                    "The downstream service failed to process the request");
        }

        return errorResponse(
                exception,
                exception.getStatusCode(),
                "The downstream service rejected the request");
    }

    @ExceptionHandler({
            WebClientRequestException.class,
            TimeoutException.class,
            SocketTimeoutException.class,
            io.netty.handler.timeout.TimeoutException.class,
            ConnectTimeoutException.class
    })
    ResponseEntity<ProblemDetail> downstreamConnectionError(
            Exception exception) {

        if (isTimeout(exception)) {
            return errorResponse(
                    exception,
                    HttpStatus.GATEWAY_TIMEOUT,
                    "The downstream service did not respond in time");
        }

        return errorResponse(
                exception,
                HttpStatus.BAD_GATEWAY,
                "Could not communicate with the downstream service");
    }

    private boolean isTimeout(Throwable exception) {
        var cause = exception;

        while (nonNull(cause)) {
            if (cause instanceof TimeoutException
                    || cause instanceof SocketTimeoutException
                    || cause instanceof io.netty.handler.timeout.TimeoutException
                    || cause instanceof ConnectTimeoutException) {
                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }

    private ResponseEntity<ProblemDetail> errorResponse(
            Exception exception,
            HttpStatusCode status,
            String detail) {

        log.warn("Downstream failure: responseStatus={}, exceptionType={}",
                status.value(), exception.getClass().getSimpleName());

        var problem = ProblemDetail.forStatusAndDetail(status, detail);
        return ResponseEntity.status(status).body(problem);
    }
}