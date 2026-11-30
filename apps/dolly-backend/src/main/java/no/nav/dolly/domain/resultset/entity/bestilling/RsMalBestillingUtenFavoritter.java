package no.nav.dolly.domain.resultset.entity.bestilling;

import tools.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBrukerUtenFavoritter;

import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RsMalBestillingUtenFavoritter {

    private Long id;
    private JsonNode bestilling;
    private String miljoer;
    private String malNavn;
    private RsBrukerUtenFavoritter bruker;
    private LocalDateTime sistOppdatert;
}
