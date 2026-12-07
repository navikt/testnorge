package no.nav.dolly.domain.resultset;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.dto.arbeidsplassencv.v1.ArbeidsplassenCVDTO;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAareg;
import com.fasterxml.jackson.annotation.JsonInclude;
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
import no.nav.testnav.libs.dto.dollybackend.v1.registre.skattekort.SkattekortRequestDTO;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.skjerming.RsSkjerming;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sykemelding.RsSykemelding;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.tpsmessagingservice.RsTpsMessaging;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.RsUdiPerson;
import no.nav.testnav.libs.dto.yrkesskade.v1.YrkesskadeRequest;

import java.util.List;

import static com.fasterxml.jackson.annotation.JsonInclude.Include;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(value = Include.NON_EMPTY)
public class BestilteKriterier {

    private List<RsAareg> aareg;
    private RsDigitalKontaktdata krrstub;
    private RsUdiPerson udistub;
    private List<RsPensjonsgivendeForFolketrygden> sigrunstubPensjonsgivende;
    private List<RsSummertSkattegrunnlag> sigrunstubSummertSkattegrunnlag;
    private Arenadata arenaforvalter;
    private PdlPersondata pdldata;
    private List<RsInstdata> instdata;
    private RsInstdataKdi instdataKdi;
    private InntektMultiplierWrapper inntektstub;
    private List<RsInntekter> inntekter;
    private PensjonData pensjonforvalter;
    private RsInntektsmelding inntektsmelding;
    private RsBregdata brregstub;
    private List<RsDokarkiv> dokarkiv;
    private List<RsFullmakt> fullmakt;
    private RsMedl medl;
    private RsHistark histark;
    private RsTpsMessaging tpsMessaging;
    private BankkontoData bankkonto;
    private RsSkjerming skjerming;
    private RsSykemelding sykemelding;
    private ArbeidsplassenCVDTO arbeidsplassenCV;
    private SkattekortRequestDTO skattekort;
    private List<YrkesskadeRequest> yrkesskader;
    private RsArbeidssoekerregisteret arbeidssoekerregisteret;
    private List<EtterlatteYtelse> etterlatteYtelser;
    private RsNomData nomdata;
    private RsKelvinAapRequestDTO kelvinAap;
    private RsOppfoelgingsvedtak14aDTO oppfoelgingsvedtak14a;
    private RsHenvendelse henvendelse;
}
