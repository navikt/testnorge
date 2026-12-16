package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "FormueOgInntektISelskapMedDeltakerfastsetting")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
public class FormueOgInntektISelskapMedDeltakerfastsetting extends Spesifisering {

    @Override
    @JsonIgnore
    public String getType() {
        return "FormueOgInntektISelskapMedDeltakerfastsetting";
    }
}
