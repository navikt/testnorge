package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "OekonomiskeForholdKnyttetTilBoligsameieEllerBoligselskap")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class OekonomiskeForholdKnyttetTilBoligsameieEllerBoligselskap extends Spesifisering {

    private Long andelAvAndreFradragsberettigedeKostnaderIBoligsameie;
    private Long andelAvAndreFradragsberettigedeKostnaderIBoligselskap;
    private Long andelAvAnnenFormueIBoligsameie;
    private Long andelAvAnnenFormueIBoligselskap;
    private Long andelAvFellesgjeldIBoligsameie;
    private Long andelAvFellesgjeldIBoligselskap;
    private Double eierandel;
    private String navn;
    private String organisasjonsnummer;

    @Override
    @JsonIgnore
    public String getType() {
        return "OekonomiskeForholdKnyttetTilBoligsameieEllerBoligselskap";
    }
}
