package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.opphold;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UdiIkkeOppholdstilatelseIkkeVilkaarIkkeVisum {

    private UdiAvslagEllerBortfall avslagEllerBortfall;
    private UdiOverigIkkeOppholdKategoriType ovrigIkkeOppholdsKategoriArsak;
    private UdiUtvistMedInnreiseForbud utvistMedInnreiseForbud;
}