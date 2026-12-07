package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.opphold;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.UdiPeriode;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UdiOppholdStatus {

    private UdiOppholdsrettType eosEllerEFTABeslutningOmOppholdsrett;
    private LocalDate eosEllerEFTABeslutningOmOppholdsrettEffektuering;
    private UdiPeriode eosEllerEFTABeslutningOmOppholdsrettPeriode;

    private UdiOppholdstillatelse eosEllerEFTAOppholdstillatelse;
    private LocalDate eosEllerEFTAOppholdstillatelseEffektuering;
    private UdiPeriode eosEllerEFTAOppholdstillatelsePeriode;

    private UdiVarighetOpphold eosEllerEFTAVedtakOmVarigOppholdsrett;
    private LocalDate eosEllerEFTAVedtakOmVarigOppholdsrettEffektuering;
    private UdiPeriode eosEllerEFTAVedtakOmVarigOppholdsrettPeriode;

    private UdiIkkeOppholdstilatelseIkkeVilkaarIkkeVisum ikkeOppholdstilatelseIkkeVilkaarIkkeVisum;

    private UdiOppholdSammeVilkaar oppholdSammeVilkaar;

    private Boolean uavklart;
}
