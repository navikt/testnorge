package no.nav.testnav.dollyfasade.provider.annotation;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.ProblemDetail;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ApiResponses({
        @ApiResponse(
                responseCode = "401",
                description = "Sikkerhetstoken mangler eller er ugyldig. Responsen kan være uten body.",
                content = @Content),
        @ApiResponse(
                responseCode = "403",
                description = "Tilgang avvist. Responsen kan være uten body.",
                content = @Content),
        @ApiResponse(
                responseCode = "502",
                description = "En underliggende tjeneste returnerte en serverfeil, eller forbindelsen til tjenesten feilet.",
                content = @Content(
                        mediaType = "application/problem+json",
                        schema = @Schema(implementation = ProblemDetail.class))),
        @ApiResponse(
                responseCode = "504",
                description = "En underliggende tjeneste svarte ikke innen tidsfristen.",
                content = @Content(
                        mediaType = "application/problem+json",
                        schema = @Schema(implementation = ProblemDetail.class)))
})
public @interface ApiErrorResponses {
}
