package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.opphold;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.UdiHarType;

import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RsUdiUtvistMedInnreiseForbud {

    private UdiHarType innreiseForbud;
    private LocalDateTime innreiseForbudVedtaksDato;
    private UdiVarighetType varighet;
}
