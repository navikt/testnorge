package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "AksjeIAksjonaerregisteret")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class AksjeIAksjonaerregisteret extends Spesifisering {

    private String aksjeklasse;
    private Long antallAksjer;
    private String isinnummer;
    private String organisasjonsnavn;
    private String organisasjonsnummer;
    private Long skattepliktigGevinstVedRealisasjonAvAksje;
    private Long skattepliktigUtbytte;
    private Long verdiFoerVerdsettingsrabattForAksje;

    @Override
    @JsonIgnore
    public String getType() {
        return "AksjeIAksjonaerregisteret";
    }
}
