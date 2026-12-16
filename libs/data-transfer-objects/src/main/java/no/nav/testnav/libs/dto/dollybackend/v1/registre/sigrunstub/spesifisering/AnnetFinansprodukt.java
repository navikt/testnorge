package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "AnnetFinansprodukt")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class AnnetFinansprodukt extends Spesifisering {

    private Long antallAndreFinansprodukter;
    private String finansproduktetsNavn;
    private String finansprodukttype;
    private Long formuesverdiForAnnetFinansprodukt;
    private Long gjeldPaaAnnetFinansprodukt;
    private String kontofoerersNavn;
    private String kontonummer;
    private String land;

    @Override
    @JsonIgnore
    public String getType() {
        return "AnnetFinansprodukt";
    }
}
