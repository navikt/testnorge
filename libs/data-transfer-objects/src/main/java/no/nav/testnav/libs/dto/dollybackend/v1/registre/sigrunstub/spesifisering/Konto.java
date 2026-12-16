package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Konto")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Konto extends Spesifisering {

    private Long andelAvBetalteMisligholdteRenter;
    private Long andelAvGjeld;
    private Long andelAvInnskudd;
    private Long andelAvOpptjenteRenter;
    private Long andelAvPaaloepteRenter;
    private Long andelAvTilbakefoerteRenter;
    private String bankensNavn;
    private Long betalteMisligholdteRenter;
    private Boolean erBoligsparekontoIAnnenEOeSStat;
    private Long gjeld;
    private Long innskudd;
    private String kontonummer;
    private String land;
    private Long opptjenteRenter;
    private String organisasjonsnummer;
    private Long paaloepteRenter;
    private Double prosentandelAvGjeldOgPaaloepteRenter;
    private Long tilbakefoerteRenter;

    @Override
    @JsonIgnore
    public String getType() {
        return "Konto";
    }
}
