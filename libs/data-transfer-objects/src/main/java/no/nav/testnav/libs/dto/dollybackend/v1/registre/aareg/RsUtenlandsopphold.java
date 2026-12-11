package no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsUtenlandsopphold {

    @Schema
    private RsPeriodeAareg periode;

    @Schema(description = "Gyldige verdier finnes i kodeverk 'LandkoderISO2'",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String land;
}
