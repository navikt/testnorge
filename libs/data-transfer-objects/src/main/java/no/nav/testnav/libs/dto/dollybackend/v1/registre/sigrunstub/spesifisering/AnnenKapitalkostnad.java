package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "AnnenKapitalkostnad")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class AnnenKapitalkostnad extends Spesifisering {

    private Long gjeldFraInkassoselskap;
    private String inkassoselskapetsNavn;
    private Long paaloepteRenterFraInkassoselskap;

    @Override
    @JsonIgnore
    public String getType() {
        return "AnnenKapitalkostnad";
    }
}
