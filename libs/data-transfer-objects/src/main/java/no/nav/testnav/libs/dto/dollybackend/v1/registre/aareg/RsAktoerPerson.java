package no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class RsAktoerPerson extends no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAktoer {

    @Schema(
            description = "Personident/fødselsnummer")
    private String ident;

    @Schema(
            description = "Gyldige verdier finnes i kodeverk 'Personidenter'")
    private String identtype;

    @Override
    @JsonIgnore
    public String getAktoertype() {
        return "PERS";
    }
}
