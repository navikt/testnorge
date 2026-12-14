package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "UnderholdsbidragSkyldigOgTilGode")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class UnderholdsbidragSkyldigOgTilGode extends Spesifisering {

    private String rapporterendeEnhetNavn;
    private String rapporterendeEnhetOrganisasjonsnummer;
    private Long skyldigUnderholdsbidrag;
    private Long underholdsbidragTilGode;

    @Override
    @JsonIgnore
    public String getType() {
        return "UnderholdsbidragSkyldigOgTilGode";
    }
}
