package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.opphold;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.RsUdiPeriode;

import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RsUdiOppholdSammeVilkaar {

    private LocalDateTime oppholdSammeVilkaarEffektuering;
    private RsUdiPeriode oppholdSammeVilkaarPeriode;
    private UdiOppholdstillatelseType oppholdstillatelseType;
    private LocalDateTime oppholdstillatelseVedtaksDato;
}