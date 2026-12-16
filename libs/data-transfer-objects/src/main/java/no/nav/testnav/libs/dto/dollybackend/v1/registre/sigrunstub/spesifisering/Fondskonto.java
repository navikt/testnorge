package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Fondskonto")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Fondskonto extends Spesifisering {

    private Long formuesverdiForKontanterMv;
    private String forsikringsselskapetsNavn;
    private String forsikringsselskapetsOrganisasjonsnummer;
    private String kontonummer;
    private Long verdiFoerVerdsettingsrabattForAksjeOgAksjefond;

    @Override
    @JsonIgnore
    public String getType() {
        return "Fondskonto";
    }
}
