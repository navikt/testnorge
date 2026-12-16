package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "VirtuellEiendel")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class VirtuellEiendel extends Spesifisering {

    private Double antall;
    private Long formuesverdiForVirtuellEiendel;
    private Boolean gjelderFlereVirtuelleEiendeler;
    private String kontonummer;
    private String land;
    private String navn;

    @Override
    @JsonIgnore
    public String getType() {
        return "VirtuellEiendel";
    }
}
