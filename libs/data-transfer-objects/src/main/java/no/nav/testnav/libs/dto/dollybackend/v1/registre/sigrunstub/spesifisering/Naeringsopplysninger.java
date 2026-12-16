package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Naeringsopplysninger")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Naeringsopplysninger extends Spesifisering {

    private Long naeringsinntekt;
    private Long naeringsinntektFordeltFraEktefelle;
    private Long naeringsinntektTilordnetInnehaver;
    private String naeringstype;
    private Long samletNaeringsinntektTilordnetInnehaverPaaSvalbard;
    private Long underskudd;
    private Long underskuddFordeltFraEktefelle;
    private Long underskuddTilordnetInnehaver;

    @Override
    @JsonIgnore
    public String getType() {
        return "Naeringsopplysninger";
    }
}
