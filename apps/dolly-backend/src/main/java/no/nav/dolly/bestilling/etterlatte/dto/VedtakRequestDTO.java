package no.nav.dolly.bestilling.etterlatte.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.etterlatte.EtterlatteYtelse;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VedtakRequestDTO {

    private EtterlatteYtelse.YtelseType type;
    private String avdoed;
    private String gjenlevende;
    private List<String> barn;
    private String soeker;
}
