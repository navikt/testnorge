package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "DeltakersAndelAvFormueOgInntekt")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class DeltakersAndelAvFormueOgInntekt extends Spesifisering {

    private Long alminneligInntekt;
    private Long beregnetInntektFraFiskeOgFangstSomIkkeGirRettTilSaerskiltFradrag;
    private Long gjeld;
    private String naeringstype;
    private String selskapetsNavn;
    private String selskapetsOrganisasjonsnummer;
    private Long underskudd;

    @Override
    @JsonIgnore
    public String getType() {
        return "DeltakersAndelAvFormueOgInntekt";
    }
}
