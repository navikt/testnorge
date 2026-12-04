package no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsPermittering {

    @Schema
    private RsPeriodeAareg permitteringsPeriode;

    @Schema
    private BigDecimal permitteringsprosent;
}
