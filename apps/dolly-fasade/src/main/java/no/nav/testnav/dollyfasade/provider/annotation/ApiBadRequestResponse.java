package no.nav.testnav.dollyfasade.provider.annotation;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ProblemDetail;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ApiResponse(
        responseCode = "400",
        description = """
                Ugyldig forespørsel eller parametere. Nav-Ident må angis når tokenet mangler brukeridentifikasjon,
                og identen må finnes i NOM. Feltet detail beskriver årsaken.
                """,
        content = @Content(
                mediaType = "application/problem+json",
                schema = @Schema(implementation = ProblemDetail.class),
                examples = @ExampleObject(
                        name = "Mangler brukeridentifikasjon",
                        value = """
                                {
                                  "type": "about:blank",
                                  "title": "Bad Request",
                                  "status": 400,
                                  "detail": "Nav-Ident header må angis når brukerdata mangler i sikkerhetstoken."
                                }
                                """)))
public @interface ApiBadRequestResponse {
}
