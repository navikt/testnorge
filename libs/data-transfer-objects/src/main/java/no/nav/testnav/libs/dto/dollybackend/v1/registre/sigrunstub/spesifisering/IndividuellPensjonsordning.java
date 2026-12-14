package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "IndividuellPensjonsordning")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class IndividuellPensjonsordning extends Spesifisering {

    private String oppgavegiverPensjonsinnbetalingerNavn;
    private String oppgavegiverPensjonsinnbetalingerOrganisasjonsnummer;
    private Long premiefond;

    @Override
    @JsonIgnore
    public String getType() {
        return "IndividuellPensjonsordning";
    }
}
