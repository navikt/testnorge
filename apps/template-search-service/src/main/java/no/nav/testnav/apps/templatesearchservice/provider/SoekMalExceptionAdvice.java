package no.nav.testnav.apps.templatesearchservice.provider;

import lombok.Builder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;

import java.time.LocalDateTime;

@RestControllerAdvice(assignableTypes = SoekMalController.class)
public class SoekMalExceptionAdvice {

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ExceptionInformation> responseStatus(ResponseStatusException exception, ServerWebExchange exchange) {
        var status = HttpStatus.valueOf(exception.getStatusCode().value());
        return ResponseEntity
                .status(status)
                .body(informationForException(status, exception.getReason(), exchange));
    }

    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(ServerWebInputException.class)
    ExceptionInformation badRequest(ServerWebExchange exchange) {
        return informationForException(
                HttpStatus.BAD_REQUEST,
                "Forespørselen har ugyldig format.",
                exchange);
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ExceptionHandler(DataIntegrityViolationException.class)
    ExceptionInformation conflict(ServerWebExchange exchange) {
        return informationForException(
                HttpStatus.CONFLICT,
                "En mal med dette navnet finnes allerede på brukeren din.",
                exchange);
    }

    @ResponseStatus(HttpStatus.FORBIDDEN)
    @ExceptionHandler(AccessDeniedException.class)
    ExceptionInformation forbidden(ServerWebExchange exchange) {
        return informationForException(
                HttpStatus.FORBIDDEN,
                "Noe gikk galt med autentiseringen.",
                exchange);
    }

    private static ExceptionInformation informationForException(
            HttpStatus status,
            String message,
            ServerWebExchange exchange
    ) {
        return ExceptionInformation.builder()
                .message(message)
                .error(status.getReasonPhrase())
                .path(exchange.getRequest().getURI().getPath())
                .status(status.value())
                .timestamp(LocalDateTime.now())
                .build();
    }

    @Builder
    public record ExceptionInformation(
            String message,
            String error,
            String path,
            Integer status,
            LocalDateTime timestamp
    ) {
    }
}
