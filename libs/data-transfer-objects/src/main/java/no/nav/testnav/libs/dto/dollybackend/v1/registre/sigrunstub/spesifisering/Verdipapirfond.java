package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Verdipapirfond")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Verdipapirfond extends Spesifisering {

    private Double antallAndeler;
    private String fondetsNavn;
    private String fondetsOrganisasjonsnummer;
    private Long formuesverdiForAndelIRentedel;
    private String isinnummer;
    private String land;
    private String oppgavegiversNavn;
    private String oppgavegiversOrganisasjonsnummer;
    private Long skattepliktigGevinstVedRealisasjonAvAndelIAksjedel;
    private Long skattepliktigGevinstVedRealisasjonAvAndelIRentedel;
    private Long skattepliktigRenteinntekt;
    private Long skattepliktigUtbytte;
    private Long verdiFoerVerdsettingsrabattForAndelIAksjedel;

    @Override
    @JsonIgnore
    public String getType() {
        return "Verdipapirfond";
    }
}
