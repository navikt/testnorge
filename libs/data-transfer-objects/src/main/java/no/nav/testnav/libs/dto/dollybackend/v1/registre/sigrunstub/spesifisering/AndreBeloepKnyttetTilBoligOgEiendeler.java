package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "AndreBeloepKnyttetTilBoligOgEiendeler")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class AndreBeloepKnyttetTilBoligOgEiendeler extends Spesifisering {

    private Long barnetsAndelAvGevinstVedRealisasjonAvFastEiendom;
    private Long barnetsAndelAvNettoLeieinntektFraFastEiendom;
    private String beskrivelseForAnnenFormue;
    private Long formuesverdiForAnnenFormue;
    private Long formuesverdiForInnboLoesoereOgFritidsbaatUnderSalgsverdigrense;
    private String kommunenummer;
    private Long kontantbeloep;
    private String land;
    private Long nettoLeieinntektOverfoertFraEktefelle;

    @Override
    @JsonIgnore
    public String getType() {
        return "AndreBeloepKnyttetTilBoligOgEiendeler";
    }
}
