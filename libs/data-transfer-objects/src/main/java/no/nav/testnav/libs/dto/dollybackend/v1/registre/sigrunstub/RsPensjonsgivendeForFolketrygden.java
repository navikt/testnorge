package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsPensjonsgivendeForFolketrygden {

    private String inntektsaar;
    @Schema(description = "Liste av map i hht {sigrunstub}/api/v1/pensjonsgivendeinntektforfolketrygden/kodeverk")
    private List<Map<String, Object>> pensjonsgivendeInntekt;
    private String testdataEier;
}
