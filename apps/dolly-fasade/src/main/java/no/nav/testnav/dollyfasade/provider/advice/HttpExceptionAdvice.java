package no.nav.testnav.dollyfasade.provider.advice;

import io.netty.channel.ConnectTimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.net.SocketTimeoutException;
import java.util.concurrent.TimeoutException;

import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class HttpExceptionAdvice {

    private static final String MESSAGE = "message";
    private static final String DETAIL = "detail";

    private final JsonMapper jsonMapper;

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> localError(ResponseStatusException exception) {

        log.warn("Local request failure: responseStatus={}, exceptionType={}",
                exception.getStatusCode().value(), exception.getClass().getSimpleName());

        return ResponseEntity.status(exception.getStatusCode())
                .headers(exception.getHeaders())
                .body(exception.getBody());
    }

    @ExceptionHandler(WebClientResponseException.class)
    ResponseEntity<ProblemDetail> downstreamError(
            WebClientResponseException exception) {

        if (exception.getStatusCode().is5xxServerError()) {
            return errorResponse(
                    exception,
                    HttpStatus.BAD_GATEWAY,
                    "The downstream service failed to process the request");
        }

        var message = getMessage(exception.getResponseBodyAsString());

        return errorResponse(
                exception,
                exception.getStatusCode(),
                isNotBlank(message) ? message : "The downstream service rejected the request");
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

    private String getMessage(String bodyAsString) {
        try {
            var body = jsonMapper.readTree(bodyAsString);

            if (body.has(MESSAGE) && body.get(MESSAGE).isString() && isNotBlank(body.get(MESSAGE).asString())) {
                return body.get(MESSAGE).asString();

            } else if (body.has(DETAIL) && body.get(DETAIL).isString() && isNotBlank(body.get(DETAIL).asString())) {
                return body.get(DETAIL).asString();
            }

            return null;

        } catch (JacksonException _) {
            return null;
        }
    }
}