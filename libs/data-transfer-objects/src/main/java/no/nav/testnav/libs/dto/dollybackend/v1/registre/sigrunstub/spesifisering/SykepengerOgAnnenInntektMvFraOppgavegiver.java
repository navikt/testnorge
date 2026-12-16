package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "SykepengerOgAnnenInntektMvFraOppgavegiver")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class SykepengerOgAnnenInntektMvFraOppgavegiver extends Spesifisering {

    private Long beloep;
    private String naeringstype;
    private String oppgavegiversNavn;
    private String oppgavegiversOrganisasjonsnummer;
    private Long utbetalingTilSelvstendigNaeringsdrivende;

    @Override
    @JsonIgnore
    public String getType() {
        return "SykepengerOgAnnenInntektMvFraOppgavegiver";
    }
}
