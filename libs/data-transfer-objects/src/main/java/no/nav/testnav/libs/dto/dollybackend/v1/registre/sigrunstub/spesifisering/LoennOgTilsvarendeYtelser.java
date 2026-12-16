package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "LoennOgTilsvarendeYtelser")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class LoennOgTilsvarendeYtelser extends Spesifisering {

    private String arbeidsgiversNavn;
    private Long beloep;
    private String land;
    private String organisasjonsnummer;
    private Long skattepliktigLoennTilBarnUnder13Aar;

    @Override
    @JsonIgnore
    public String getType() {
        return "LoennOgTilsvarendeYtelser";
    }
}
