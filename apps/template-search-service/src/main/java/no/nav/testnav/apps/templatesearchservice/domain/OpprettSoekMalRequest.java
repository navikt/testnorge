package no.nav.testnav.apps.templatesearchservice.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tools.jackson.databind.JsonNode;

public record OpprettSoekMalRequest(
        @NotBlank @Size(max = 100) String malNavn,
        @NotNull
        @Schema(
                type = "object",
                anyOf = {TenorRequest.class, DollySoekRequest.class},
                description = "Søkekriterier fra Tenor- eller Dolly-søket. Fødselsnummer og d-nummer kan ikke lagres i maler.")
        JsonNode soekKriterier
) {
}
