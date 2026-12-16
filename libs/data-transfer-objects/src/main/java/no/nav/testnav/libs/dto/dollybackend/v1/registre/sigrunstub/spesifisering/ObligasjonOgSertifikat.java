package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "ObligasjonOgSertifikat")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class ObligasjonOgSertifikat extends Spesifisering {

    private Long antallObligasjonerOgSertifikater;
    private String finansproduktidentifikatortype;
    private Long formuesverdiForObligasjonOgSertifikat;
    private String kontofoerersNavn;
    private String kontonummer;
    private String land;
    private Long renteinntektAvObligasjonOgSertifikat;
    private String rentepapiretsNavn;
    private Long skattepliktigGevinstVedRealisasjonAvObligasjonOgSertifikat;

    @Override
    @JsonIgnore
    public String getType() {
        return "ObligasjonOgSertifikat";
    }
}
