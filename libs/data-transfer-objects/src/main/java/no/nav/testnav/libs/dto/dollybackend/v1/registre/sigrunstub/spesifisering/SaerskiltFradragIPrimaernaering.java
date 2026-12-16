package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "SaerskiltFradragIPrimaernaering")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class SaerskiltFradragIPrimaernaering extends Spesifisering {

    private Long andelAvFradragPerKommune;
    private Long grunnlagForBeregningAvSaerskiltFradragForReindrift;
    private String kommunenummer;
    private Double prosentandel;
    private Long saerskiltFradragForReindrift;
    private Long totaltSaerskiltFradragForReindriftFoerFordelingTilFraEktefelle;

    @Override
    @JsonIgnore
    public String getType() {
        return "SaerskiltFradragIPrimaernaering";
    }
}
