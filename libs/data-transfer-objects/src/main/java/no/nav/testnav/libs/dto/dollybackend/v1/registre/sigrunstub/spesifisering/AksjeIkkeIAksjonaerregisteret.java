package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "AksjeIkkeIAksjonaerregisteret")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class AksjeIkkeIAksjonaerregisteret extends Spesifisering {

    private Double antallAksjer;
    private String kontofoerersNavn;
    private String kontonummer;
    private String land;
    private String organisasjonsnavn;
    private String organisasjonsnummer;
    private Long skattepliktigGevinstVedRealisasjonAvAksje;
    private Long skattepliktigUtbytte;
    private Long verdiFoerVerdsettingsrabattForAksje;

    @Override
    @JsonIgnore
    public String getType() {
        return "AksjeIkkeIAksjonaerregisteret";
    }
}
