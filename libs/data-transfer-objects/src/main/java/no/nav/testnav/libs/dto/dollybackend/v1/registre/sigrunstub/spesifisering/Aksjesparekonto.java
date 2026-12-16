package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Aksjesparekonto")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Aksjesparekonto extends Spesifisering {

    private String finansinstitusjonNavn;
    private String finansinstitusjonOrganisasjonsnummer;
    private Long formuesverdiForKontanter;
    private String kontonummer;
    private String land;
    private Long skattepliktigGevinstVedRealisasjon;
    private Long verdiFoerVerdsettingsrabattForAksjedel;

    @Override
    @JsonIgnore
    public String getType() {
        return "Aksjesparekonto";
    }
}
