package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "GrunnlagKnyttetTilLottaker")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class GrunnlagKnyttetTilLottaker extends Spesifisering {

    private Long naeringsinntektForLottaker;
    private String oppdragsgiversNavn;
    private String oppdragsgiversOrganisasjonsnummer;
    private Long sykepengerOgLottFraOppdragsgiver;
    private Long underskuddForLottaker;

    @Override
    @JsonIgnore
    public String getType() {
        return "GrunnlagKnyttetTilLottaker";
    }
}
