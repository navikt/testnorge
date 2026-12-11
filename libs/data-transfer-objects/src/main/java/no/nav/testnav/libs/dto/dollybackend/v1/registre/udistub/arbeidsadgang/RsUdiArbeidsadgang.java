package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.arbeidsadgang;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.RsUdiPeriode;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.UdiHarType;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RsUdiArbeidsadgang {

    private UdiArbeidOmfangType arbeidsOmfang;
    private UdiHarType harArbeidsAdgang;
    private RsUdiPeriode periode;
    private UdiArbeidsadgangType typeArbeidsadgang;
    private String forklaring;
    private String hjemmel;
}
