package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Livsforsikring")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Livsforsikring extends Spesifisering {

    private Long avkastningAvKapitalforsikringsavtale;
    private String forsikringsnummer;
    private String livsforsikringsselskapetsNavn;
    private String livsforsikringsselskapetsOrganisasjonsnummer;
    private Long skattepliktigTerminutbetalingFraLivrente;
    private Long skattepliktigUtbetalingFraKapitalforsikringUtenGarantertAvkastning;

    @Override
    @JsonIgnore
    public String getType() {
        return "Livsforsikring";
    }
}
