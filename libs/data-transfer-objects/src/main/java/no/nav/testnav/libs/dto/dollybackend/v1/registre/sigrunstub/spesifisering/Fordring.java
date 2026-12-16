package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Fordring")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Fordring extends Spesifisering {

    private Long formuesverdi;
    private Long opptjenteRenter;
    private String selskapetsNavn;
    private String selskapetsOrganisasjonsnummer;
    private String selskapetsUtenlandskeIdentifikator;
    private String skyldner;

    @Override
    @JsonIgnore
    public String getType() {
        return "Fordring";
    }
}
