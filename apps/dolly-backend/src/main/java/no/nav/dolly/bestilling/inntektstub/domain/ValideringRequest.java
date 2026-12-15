package no.nav.dolly.bestilling.inntektstub.domain;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValideringRequest {

    private String maaned;
    private Inntekt.InntektType inntektstype;
    private Boolean inngaarIGrunnlagForTrekk;
    private Boolean utloeserArbeidsgiveravgift;
    private String fordel;
    private String skatteOgAvgiftsregel;
    private String beskrivelse;
    private String antall;
    private String skattemessigBosattILand;
    private String opptjeningsland;
    private String tilleggsinformasjonstype;
    private String aaretUtbetalingenGjelderFor;
    private String inntjeningsforhold;
    private String persontype;
    private String etterbetalingsperiodeStart;
    private String etterbetalingsperiodeSlutt;
    private String grunnpensjonsbeloep;
    private String tilleggspensjonsbeloep;
    private String ufoeregrad;
    private String pensjonsgrad;
    private String heravEtterlattepensjon;
    private String pensjonTidsromStart;
    private String pensjonTidsromSlutt;
}
