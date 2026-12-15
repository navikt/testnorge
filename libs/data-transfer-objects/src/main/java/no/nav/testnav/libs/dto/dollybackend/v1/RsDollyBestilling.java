package no.nav.testnav.libs.dto.dollybackend.v1;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import no.nav.testnav.libs.dto.arbeidsplassencv.v1.ArbeidsplassenCVDTO;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAareg;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.arbeidssoekerregistrering.RsArbeidssoekerregisteret;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.arena.Arenadata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.breg.RsBregdata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.dokarkiv.RsDokarkiv;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.etterlatte.EtterlatteYtelse;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.fullmakt.RsFullmakt;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.henvendelse.RsHenvendelse;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.histark.RsHistark;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.RsInntektsmelding;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.InntektMultiplierWrapper;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekter;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inst.RsInstdata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inst.RsInstdataKdi;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.kelvinaap.RsKelvinAapRequestDTO;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.kontoregister.BankkontoData;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.krrstub.RsDigitalKontaktdata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.medl.RsMedl;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.nomdata.RsNomData;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.oppfoelgingsvedtak14a.RsOppfoelgingsvedtak14aDTO;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.pdldata.PdlPersondata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.pensjon.PensjonData;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsPensjonsgivendeForFolketrygden;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsSummertSkattegrunnlag;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.skjerming.RsSkjerming;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sykemelding.RsSykemelding;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.tpsmessagingservice.RsTpsMessaging;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.RsUdiPerson;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.skattekort.SkattekortRequestDTO;
import no.nav.testnav.libs.dto.yrkesskade.v1.YrkesskadeRequest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class RsDollyBestilling {

    @JsonIgnore
    private long id; // Ved gjenopprett vil denne ID ha verdi fra bestillingen som gjenopprettes

    @Schema(description = "Sett av miljøer bestillingen skal deployes til")
    private Set<String> environments;

    @Schema(description = "Navn på malbestillling")
    private String beskrivelse;
    private String malBestillingNavn;
    private RsNomData nomdata;
    private PdlPersondata pdldata;
    private RsDigitalKontaktdata krrstub;
    private List<RsFullmakt> fullmakt;
    private RsMedl medl;
    private List<RsInstdata> instdata;
    private RsInstdataKdi instdataKdi;
    private List<RsAareg> aareg;
    private List<RsPensjonsgivendeForFolketrygden> sigrunstubPensjonsgivende;
    private List<RsSummertSkattegrunnlag> sigrunstubSummertSkattegrunnlag;

    /**
     * @deprecated Use inntekter instead
     */
    @Deprecated(forRemoval = false)
    private InntektMultiplierWrapper inntektstub;
    private List<RsInntekter> inntekter;

    private Arenadata arenaforvalter;
    private RsUdiPerson udistub;
    private PensjonData pensjonforvalter;
    private RsInntektsmelding inntektsmelding;
    private RsBregdata brregstub;
    private List<RsDokarkiv> dokarkiv;
    private RsHistark histark;
    private RsSykemelding sykemelding;
    private RsTpsMessaging tpsMessaging;
    private BankkontoData bankkonto;
    private RsSkjerming skjerming;
    private ArbeidsplassenCVDTO arbeidsplassenCV;
    private SkattekortRequestDTO skattekort;
    private List<YrkesskadeRequest> yrkesskader;
    private RsArbeidssoekerregisteret arbeidssoekerregisteret;
    private List<EtterlatteYtelse> etterlatteYtelser;
    private RsKelvinAapRequestDTO kelvinAap;
    private RsOppfoelgingsvedtak14aDTO oppfoelgingsvedtak14a;
    @Schema(description = "Henvendelse er kun støttet med legg-til/endre for personer tilhørende (tag) Salesforce")
    private RsHenvendelse henvendelse;

    public List<RsAareg> getAareg() {
        if (isNull(aareg)) {
            aareg = new ArrayList<>();
        }
        return aareg;
    }

    public Set<String> getEnvironments() {
        if (isNull(environments)) {
            environments = new HashSet<>();
        }
        return environments;
    }

    public List<RsSummertSkattegrunnlag> getSigrunstubSummertSkattegrunnlag() {
        if (isNull(sigrunstubSummertSkattegrunnlag)) {
            sigrunstubSummertSkattegrunnlag = new ArrayList<>();
        }
        return sigrunstubSummertSkattegrunnlag;
    }

    public List<RsPensjonsgivendeForFolketrygden> getSigrunstubPensjonsgivende() {
        if (isNull(sigrunstubPensjonsgivende)) {
            sigrunstubPensjonsgivende = new ArrayList<>();
        }
        return sigrunstubPensjonsgivende;
    }

    public List<RsInntekter> getInntekter() {
        if (isNull(inntekter)) {
            inntekter = new ArrayList<>();
        }
        return inntekter;
    }

    public List<RsInstdata> getInstdata() {
        if (isNull(instdata)) {
            instdata = new ArrayList<>();
        }
        return instdata;
    }

    public List<RsFullmakt> getFullmakt() {
        if (isNull(fullmakt)) {
            fullmakt = new ArrayList<>();
        }
        return fullmakt;
    }

    public List<YrkesskadeRequest> getYrkesskader() {
        if (isNull(yrkesskader)) {
            yrkesskader = new ArrayList<>();
        }
        return yrkesskader;
    }

    public List<RsDokarkiv> getDokarkiv() {
        if (isNull(dokarkiv)) {
            dokarkiv = new ArrayList<>();
        }
        return dokarkiv;
    }

    public List<EtterlatteYtelse> getEtterlatteYtelser() {
        if (isNull(etterlatteYtelser)) {
            etterlatteYtelser = new ArrayList<>();
        }
        return etterlatteYtelser;
    }

    @JsonIgnore
    public boolean isPensjon() {
        return nonNull(pensjonforvalter);
    }

    @JsonIgnore
    public boolean isExistInntekstsmelding() {
        return nonNull(inntektsmelding);
    }
}
