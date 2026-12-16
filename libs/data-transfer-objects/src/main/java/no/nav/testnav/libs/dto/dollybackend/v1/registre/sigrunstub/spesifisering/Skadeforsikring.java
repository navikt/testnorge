package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Skadeforsikring")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Skadeforsikring extends Spesifisering {

    private String skadeforsikringsselskapetsNavn;
    private String skadeforsikringsselskapetsOrganisasjonsnummer;
    private String skadenummer;
    private Long utbetalingFraSkadeforsikring;

    @Override
    @JsonIgnore
    public String getType() {
        return "Skadeforsikring";
    }
}
