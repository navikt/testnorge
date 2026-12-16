package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "PrivatGjeldsforholdUtenforVirksomhet")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class PrivatGjeldsforholdUtenforVirksomhet extends Spesifisering {

    private String fordringshaver;
    private Long gjeld;
    private String organisasjonsnummer;
    private Long paaloepteRenter;

    @Override
    @JsonIgnore
    public String getType() {
        return "PrivatGjeldsforholdUtenforVirksomhet";
    }
}
