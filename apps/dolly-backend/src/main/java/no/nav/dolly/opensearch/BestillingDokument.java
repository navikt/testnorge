package no.nav.dolly.opensearch;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.dolly.bestilling.skattekort.domain.SkattekortRequest;
import no.nav.testnav.libs.dto.arbeidsplassencv.v1.ArbeidsplassenCVDTO;
import no.nav.testnav.libs.dto.dollybackend.v1.brukertype.BrukerType;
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
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.RsUdiPerson;
import no.nav.testnav.libs.dto.yrkesskade.v1.YrkesskadeRequest;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class BestillingDokument implements Persistable<Long> {

    // Legg til system som skal indekseres for soek vha OpenSearch

    @Id
    private Long id;
    
    private PdlPersondata pdldata;
    
    private RsDigitalKontaktdata krrstub;
    
    private List<RsFullmakt> fullmakt;
    
    private RsMedl medl;
    
    private List<RsInstdata> instdata;

    private RsInstdataKdi instdataKdi;
    
    private List<RsAareg> aareg;
    
    private List<RsPensjonsgivendeForFolketrygden> sigrunstubPensjonsgivende;
    
    private List<RsSummertSkattegrunnlag> sigrunstubSummertSkattegrunnlag;
    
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
    
    private BankkontoData bankkonto;
    
    private RsSkjerming skjerming;
    
    private ArbeidsplassenCVDTO arbeidsplassenCV;
    
    private SkattekortRequest skattekort;
    
    private List<YrkesskadeRequest> yrkesskader;
    
    private RsArbeidssoekerregisteret arbeidssoekerregisteret;
    
    private List<String> identer;
    
    private List<String> miljoer;
    
    private List<EtterlatteYtelse> etterlatteYtelser;
    
    private RsNomData nomdata;

    private RsKelvinAapRequestDTO kelvinAap;

    private RsOppfoelgingsvedtak14aDTO oppfoelgingsvedtak14a;

    private RsHenvendelse henvendelse;

    private BrukerType brukerType;
    private String orgnr;

    @Transient
    @JsonIgnore
    private boolean ignore;

    @Override
    @JsonIgnore
    @Transient
    public boolean isNew() {

        return false;
    }

    public List<String> getIdenter() {
        if (isNull(identer)) {
            identer = new ArrayList<>();
        }
        return identer;
    }
}
