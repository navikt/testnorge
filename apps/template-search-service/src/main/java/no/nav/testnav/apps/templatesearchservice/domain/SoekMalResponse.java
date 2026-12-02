package no.nav.testnav.apps.templatesearchservice.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record SoekMalResponse(
        Long id,
        String malNavn,
        @Schema(type = "object", anyOf = {TenorRequest.class, DollySoekRequest.class})
        JsonNode soekKriterier,
        Instant opprettet,
        Instant sistOppdatert
) {
}
