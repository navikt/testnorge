package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "PrivatFordringUtenforVirksomhetTilPrivatperson")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class PrivatFordringUtenforVirksomhetTilPrivatperson extends Spesifisering {

    private Long formuesverdi;
    private String skyldner;

    @Override
    @JsonIgnore
    public String getType() {
        return "PrivatFordringUtenforVirksomhetTilPrivatperson";
    }
}
