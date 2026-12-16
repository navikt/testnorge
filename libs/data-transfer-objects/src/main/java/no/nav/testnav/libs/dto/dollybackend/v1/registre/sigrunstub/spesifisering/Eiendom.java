package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Eiendom")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Eiendom extends Spesifisering {

    private String aksjeboenhetsnummer;
    private Double andelAvFormuesverdi;
    private Double andelAvGevinstEllerTapVedRealisasjonAvEiendom;
    private Double andelAvNettoLeieinntektEllerUnderskudd;
    private Double andelAvNettoinntektEllerUnderskuddFraKaarOgFoederaadsytelser;
    private String andelsnummer;
    private Long beloep;
    private Long beregnetMarkedsverdiForBolig;
    private String boligselskapetsEllerBoligsameietsNavn;
    private Long boligverdiForUseksjonertBoenhet;
    private String bruksnummer;
    private Boolean eiendommenHarFlereAdresser;
    private Double eierandel;
    private String festenummer;
    private Long formuesverdi;
    private Long formuesverdiForFormuesandel;
    private Long formuesverdiForFormuesandelForUseksjonertBoenhet;
    private String gaardsnummer;
    private String gateadresse;
    private Long gevinstVedRealisasjonAvFastEiendom;
    private String husbokstav;
    private String husnummer;
    private String kommunenummer;
    private String land;
    private String navn;
    private Long nettoLeieinntektForAndel;
    private Long nettoinntektForAndel;
    private String organisasjonsnummer;
    private String postnummer;
    private String poststedsnavn;
    private String seksjonsnummer;
    private Long tapVedRealisasjonAvFastEiendom;
    private String utleieformidlersNavn;
    private String utleieformidlersOrganisasjonsnummer;
    private String utleietype;

    @Override
    @JsonIgnore
    public String getType() {
        return "Eiendom";
    }
}
