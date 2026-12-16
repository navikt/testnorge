package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "VirtuellValuta")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class VirtuellValuta extends Spesifisering {

    private Double antall;
    private Long formuesverdiForVirtuellValuta;
    private Boolean gjelderFlereVirtuelleValutaer;
    private String kontonummer;
    private String land;
    private String virtuellValutanavn;

    @Override
    @JsonIgnore
    public String getType() {
        return "VirtuellValuta";
    }
}
