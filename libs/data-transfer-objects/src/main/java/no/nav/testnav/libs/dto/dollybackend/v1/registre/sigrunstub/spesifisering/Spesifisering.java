package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", visible = true)
@JsonSubTypes({
        @JsonSubTypes.Type(value = AksjeIAksjonaerregisteret.class, name = "AksjeIAksjonaerregisteret"),
        @JsonSubTypes.Type(value = AksjeIkkeIAksjonaerregisteret.class, name = "AksjeIkkeIAksjonaerregisteret"),
        @JsonSubTypes.Type(value = Aksjesparekonto.class, name = "Aksjesparekonto"),
        @JsonSubTypes.Type(value = AndreBeloepKnyttetTilBoligOgEiendeler.class, name = "AndreBeloepKnyttetTilBoligOgEiendeler"),
        @JsonSubTypes.Type(value = AnnenKapitalkostnad.class, name = "AnnenKapitalkostnad"),
        @JsonSubTypes.Type(value = AnnetFinansprodukt.class, name = "AnnetFinansprodukt"),
        @JsonSubTypes.Type(value = ArbeidTrygdOgPensjon.class, name = "ArbeidTrygdOgPensjon"),
        @JsonSubTypes.Type(value = BankLaanOgForsikring.class, name = "BankLaanOgForsikring"),
        @JsonSubTypes.Type(value = DeltakersAndelAvFormueOgInntekt.class, name = "DeltakersAndelAvFormueOgInntekt"),
        @JsonSubTypes.Type(value = EiendelerOgFasteEiendommer.class, name = "EiendelerOgFasteEiendommer"),
        @JsonSubTypes.Type(value = Eiendom.class, name = "Eiendom"),
        @JsonSubTypes.Type(value = Finans.class, name = "Finans"),
        @JsonSubTypes.Type(value = Fondskonto.class, name = "Fondskonto"),
        @JsonSubTypes.Type(value = Fordring.class, name = "Fordring"),
        @JsonSubTypes.Type(value = FormueOgInntektISelskapMedDeltakerfastsetting.class, name = "FormueOgInntektISelskapMedDeltakerfastsetting"),
        @JsonSubTypes.Type(value = FritidsbaatMedSalgsverdiOverSalgsverdigrense.class, name = "FritidsbaatMedSalgsverdiOverSalgsverdigrense"),
        @JsonSubTypes.Type(value = Generisk.class, name = "Generisk"),
        @JsonSubTypes.Type(value = GrunnlagKnyttetTilLottaker.class, name = "GrunnlagKnyttetTilLottaker"),
        @JsonSubTypes.Type(value = IndividuellPensjonsordning.class, name = "IndividuellPensjonsordning"),
        @JsonSubTypes.Type(value = KapitalisertFesteavgift.class, name = "KapitalisertFesteavgift"),
        @JsonSubTypes.Type(value = Kjoeretoey.class, name = "Kjoeretoey"),
        @JsonSubTypes.Type(value = KollektivPensjonsordning.class, name = "KollektivPensjonsordning"),
        @JsonSubTypes.Type(value = Konto.class, name = "Konto"),
        @JsonSubTypes.Type(value = Livsforsikring.class, name = "Livsforsikring"),
        @JsonSubTypes.Type(value = LoennOgTilsvarendeYtelser.class, name = "LoennOgTilsvarendeYtelser"),
        @JsonSubTypes.Type(value = Naering.class, name = "Naering"),
        @JsonSubTypes.Type(value = Naeringsopplysninger.class, name = "Naeringsopplysninger"),
        @JsonSubTypes.Type(value = ObligasjonOgSertifikat.class, name = "ObligasjonOgSertifikat"),
        @JsonSubTypes.Type(value = OekonomiskeForholdKnyttetTilBoligsameieEllerBoligselskap.class, name = "OekonomiskeForholdKnyttetTilBoligsameieEllerBoligselskap"),
        @JsonSubTypes.Type(value = PrivatFordringUtenforVirksomhetTilPrivatperson.class, name = "PrivatFordringUtenforVirksomhetTilPrivatperson"),
        @JsonSubTypes.Type(value = PrivatGjeldsforholdUtenforVirksomhet.class, name = "PrivatGjeldsforholdUtenforVirksomhet"),
        @JsonSubTypes.Type(value = SaerskiltFradragIPrimaernaering.class, name = "SaerskiltFradragIPrimaernaering"),
        @JsonSubTypes.Type(value = SamletGjeldOgFormuesobjekterINaering.class, name = "SamletGjeldOgFormuesobjekterINaering"),
        @JsonSubTypes.Type(value = Skadeforsikring.class, name = "Skadeforsikring"),
        @JsonSubTypes.Type(value = SkyldigRestskatt.class, name = "SkyldigRestskatt"),
        @JsonSubTypes.Type(value = SykepengerOgAnnenInntektMvFraOppgavegiver.class, name = "SykepengerOgAnnenInntektMvFraOppgavegiver"),
        @JsonSubTypes.Type(value = UnderholdsbidragSkyldigOgTilGode.class, name = "UnderholdsbidragSkyldigOgTilGode"),
        @JsonSubTypes.Type(value = Verdipapirfond.class, name = "Verdipapirfond"),
        @JsonSubTypes.Type(value = VirtuellEiendel.class, name = "VirtuellEiendel"),
        @JsonSubTypes.Type(value = VirtuellValuta.class, name = "VirtuellValuta")
})

@Data
@SuperBuilder
@JsonInclude(JsonInclude.Include.NON_NULL)
@NoArgsConstructor
public abstract class Spesifisering {

    private String type;

    @JsonProperty("type")
    public void setType(String type) {
        this.type = type;
    }

    @Schema(description = "Type av spesifisering for Grunnlag")
    public abstract String getType();
}
