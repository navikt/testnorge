import React, { useEffect, useRef } from 'react'
import { TidligereBestillinger } from '@/pages/gruppe/PersonVisning/TidligereBestillinger/TidligereBestillinger'
import { PersonMiljoeinfo } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PersonMiljoeinfo'
import BeskrivelseConnector from '@/components/beskrivelse/BeskrivelseConnector'
import { SlettDialog } from '@/components/ui/button/SlettDialog/SlettDialog'
import { BestillingSammendragDialog } from '@/components/bestilling/sammendrag/BestillingSammendragDialog'
import './PersonVisning.less'
import { PdlPersonMiljoeInfo } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlPersonMiljoeinfo'
import { HendelseIdPersonMiljoeInfo } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/HendelseIdPersonMiljoeInfo'
import { PdlfVisning } from '@/components/fagsystem/pdlf/visning/PdlfVisning'
import { ErrorBoundary } from '@/components/ui/appError/ErrorBoundary'
import { FrigjoerButton } from '@/components/ui/button/FrigjoerButton/FrigjoerButton'
import { useNavigate } from 'react-router'
import { getBestillingsListe } from '@/ducks/bestillingStatus'
import { RelatertPersonImportButton } from '@/components/ui/button/RelatertPersonImportButton/RelatertPersonImportButton'
import { useAsync } from 'react-use'
import { DollyApi } from '@/service/Api'
import { GjenopprettPerson } from '@/components/bestilling/gjenopprett/GjenopprettPerson'
import {
	BrregVisning,
	sjekkManglerBrregData,
} from '@/components/fagsystem/brregstub/visning/BrregVisning'
import {
	PensjonVisning,
	sjekkManglerPensjonData,
} from '@/components/fagsystem/pensjon/visning/PensjonVisning'
import { AaregVisning, sjekkManglerAaregData } from '@/components/fagsystem/aareg/visning/Visning'
import { useArbeidsforhold } from '@/utils/hooks/useDollyOrganisasjoner'
import {
	useArbeidsplassencvData,
	useArenaData,
	useDokarkivData,
	useHistarkData,
	usePensjonsavtaleData,
	usePoppData,
	useTpDataForhold,
	useTransaksjonIdData,
	useTransaksjonIdPensjon,
} from '@/utils/hooks/useFagsystemer'
import {
	sjekkManglerTpData,
	TpVisning,
} from '@/components/fagsystem/tjenestepensjon/visning/TpVisning'
import { InstVisning, sjekkManglerInstData } from '@/components/fagsystem/inst/visning/InstVisning'
import {
	harAaregBestilling,
	harAfpOffentligBestilling,
	harApBestilling,
	harArbeidsplassenBestilling,
	harArbeidssoekerregisteretBestilling,
	harArenaBestilling,
	harDokarkivBestilling,
	harHistarkBestilling,
	harInntektsmeldingBestilling,
	harInntektstubBestilling,
	harInstBestilling,
	harKdiBestilling,
	harKelvinAapBestilling,
	harMedlBestilling,
	harOppfoelgingsvedtak14aBestilling,
	harHenvendelseBestilling,
	harPensjonavtaleBestilling,
	harPoppBestilling,
	harSigrunstubPensjonsgivendeInntekt,
	harSigrunstubSummertSkattegrunnlag,
	harSkattekortBestilling,
	harSykemeldingBestilling,
	harTpBestilling,
	harUdistubBestilling,
	harUforetrygdBestilling,
	harYrkesskaderBestilling,
} from '@/utils/SjekkBestillingFagsystem'
import {
	AlderspensjonVisning,
	sjekkManglerApData,
} from '@/components/fagsystem/alderspensjon/visning/AlderspensjonVisning'
import { ArbeidsplassenVisning } from '@/components/fagsystem/arbeidsplassen/visning/Visning'
import { MedlVisning } from '@/components/fagsystem/medl/visning'
import { useMedlPerson } from '@/utils/hooks/useMedl'
import { SykemeldingPanel } from '@/components/fagsystem/sykdom/visning/Visning'
import {
	sjekkManglerUforetrygdData,
	UforetrygdVisning,
} from '@/components/fagsystem/uforetrygd/visning/UforetrygdVisning'
import { usePensjonEnvironments } from '@/utils/hooks/useEnvironments'
import { SigrunstubPensjonsgivendeVisning } from '@/components/fagsystem/sigrunstubPensjonsgivende/visning/Visning'
import { useUdistub } from '@/utils/hooks/useUdistub'
import { useTenorIdent } from '@/utils/hooks/useTenorSoek'
import { SkatteetatenVisning } from '@/components/fagsystem/skatteetaten/visning/SkatteetatenVisning'
import { PdlVisning } from '@/components/fagsystem/pdl/visning/PdlVisning'
import { useOrganisasjonMiljoe } from '@/utils/hooks/useOrganisasjonTilgang'
import { useSkattekort } from '@/utils/hooks/useSkattekort'
import { SkattekortVisning } from '@/components/fagsystem/skattekort/visning/Visning'
import { PensjonsavtaleVisning } from '@/components/fagsystem/pensjonsavtale/visning/PensjonsavtaleVisning'
import { useMockOppsett } from '@/utils/hooks/usePensjon'
import { AfpOffentligVisning } from '@/components/fagsystem/afpOffentlig/visning/AfpOffentligVisning'
import {
	sjekkManglerYrkesskadeData,
	YrkesskaderVisning,
} from '@/components/fagsystem/yrkesskader/visning/YrkesskaderVisning'
import { InntektsmeldingVisning } from '@/components/fagsystem/inntektsmelding/visning/Visning'
import { InntektstubVisning } from '@/components/fagsystem/inntektstub/visning/Visning'
import { ArenaVisning } from '@/components/fagsystem/arena/visning/ArenaVisning'
import { KrrVisning } from '@/components/fagsystem/krrstub/visning/KrrVisning'
import { sjekkManglerUdiData, UdiVisning } from '@/components/fagsystem/udistub/visning/UdiVisning'
import DokarkivVisning, {
	sjekkManglerDokarkivData,
} from '@/components/fagsystem/dokarkiv/visning/Visning'
import HistarkVisning from '@/components/fagsystem/histark/visning/Visning'
import { useArbeidssoekerregistrering } from '@/utils/hooks/useArbeidssoekerregisteret'
import { ArbeidssoekerregisteretVisning } from '@/components/fagsystem/arbeidssoekerregisteret/visning/ArbeidssoekerregisteretVisning'
import { usePensjonsgivendeInntekt, useSummertSkattegrunnlag } from '@/utils/hooks/useSigrunstub'
import { SigrunstubSummertSkattegrunnlagVisning } from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/visning/Visning'
import { useNomData } from '@/utils/hooks/useNom'
import { NavAnsattVisning } from '@/components/fagsystem/nom/visning/Visning'
import { useTimedOutFagsystemer } from '@/utils/hooks/useTimedOutFagsystemer'
import { usePdlForvalterPerson } from '@/utils/hooks/usePdlForvalter'
import { useKelvinAapBehandlingStatus } from '@/utils/hooks/useKelvin'
import { KelvinAapVisning } from '@/components/fagsystem/kelvin/visning/KelvinAapVisning'
import { KdiVisning, sjekkManglerKdiData } from '@/components/fagsystem/kdi/visning/KdiVisning'
import { useInstData, useKdiData } from '@/utils/hooks/useInstitusjon'
import { useOppfoelgingsvedtak14a } from '@/utils/hooks/useOppfoelgingsvedtak14a'
import { Oppfoelgingsvedtak14aVisning } from '@/components/fagsystem/oppfoelgingsvedtak14a/visning/Oppfoelgingsvedtak14aVisning'
import { useHenvendelser } from '@/utils/hooks/useHenvendelse'
import { usePdlAktoerId } from '@/utils/hooks/usePdlPerson'
import { HenvendelseVisning } from '@/components/fagsystem/henvendelse/visning/HenvendelseVisning'
import { Button, InfoCard } from '@navikt/ds-react'
import { InformationSquareFillIcon, PlusCircleIcon } from '@navikt/aksel-icons'
import { OpprettMal } from '@/pages/maler/OpprettMal'
import { malTyper } from '@/pages/maler/MalDialog'
import { getIdenttypeFraIdent } from '@/utils/identtype'

export const DEFAULT_RETRY_COUNT = 8

interface PersonVisningProps {
	fetchDataFraFagsystemer: any
	data: any
	bestillingIdListe: any
	ident: any
	brukertype: any
	loading: any
	slettPerson: any
	leggTilPaaPerson: any
	iLaastGruppe: any
}

const PersonVisning = (props: PersonVisningProps) => {
	const {
		fetchDataFraFagsystemer,
		data,
		bestillingIdListe,
		ident,
		brukertype,
		loading,
		slettPerson,
		leggTilPaaPerson,
		iLaastGruppe,
	} = props
	const { gruppeId } = ident
	const { organisasjonMiljoe } = useOrganisasjonMiljoe()
	const tilgjengeligMiljoe = organisasjonMiljoe?.miljoe
	const { pdlforvalterPerson } = usePdlForvalterPerson(ident?.ident)
	const bestillinger: any[] = []
	if (ident.bestillinger) {
		ident.bestillinger.map((b: any) => {
			bestillinger[b.id] = b
		})
	}
	const bestillingListe = getBestillingsListe(bestillinger, bestillingIdListe)
	const bestilling = bestillinger?.[bestillingIdListe?.[0]]

	useEffect(() => {
		fetchDataFraFagsystemer(bestillinger)
	}, [])

	const bestillingerFagsystemer = ident?.bestillinger?.map((i: any) => i.bestilling) || []

	const {
		loading: loadingAareg,
		arbeidsforhold,
		error: aaregError,
		muterArbeidsforhold,
	} = useArbeidsforhold(
		ident.ident,
		harAaregBestilling(bestillingerFagsystemer) || ident?.master === 'PDL',
	)

	const visArbeidsforhold =
		ident?.master !== 'PDL' || arbeidsforhold?.some((miljodata) => miljodata?.data?.length > 0)

	const { loading: loadingSkattekort, skattekortData } = useSkattekort(
		ident.ident,
		harSkattekortBestilling(bestillingerFagsystemer),
	)

	const {
		medl,
		loading: loadingMedl,
		error: medlError,
	} = useMedlPerson(
		ident.ident,
		harMedlBestilling(bestillingerFagsystemer) || ident?.master === 'PDL',
	)

	const {
		loading: loadingUdistub,
		udistub,
		error: udistubError,
	} = useUdistub(
		ident.ident,
		harUdistubBestilling(bestillingerFagsystemer) || ident?.master === 'PDL',
		harUdistubBestilling(bestillingerFagsystemer) ? DEFAULT_RETRY_COUNT : 0,
	)

	const {
		loading: loadingSigrunstubPensjonsgivendeInntekt,
		data: sigrunstubPensjonsgivendeInntekt,
	} = usePensjonsgivendeInntekt(
		ident.ident,
		harSigrunstubPensjonsgivendeInntekt(bestillingerFagsystemer) || ident?.master === 'PDL',
		harSigrunstubPensjonsgivendeInntekt(bestillingerFagsystemer) ? DEFAULT_RETRY_COUNT : 0,
	)

	const { loading: loadingSigrunstubSummertSkattegrunnlag, data: sigrunstubSummertSkattegrunnlag } =
		useSummertSkattegrunnlag(
			ident.ident,
			harSigrunstubSummertSkattegrunnlag(bestillingerFagsystemer) || ident?.master === 'PDL',
			harSigrunstubSummertSkattegrunnlag(bestillingerFagsystemer) ? DEFAULT_RETRY_COUNT : 0,
		)

	const { loading: loadingTpDataForhold, tpDataForhold } = useTpDataForhold(
		ident.ident,
		harTpBestilling(bestillingerFagsystemer),
	)

	const { loading: loadingPensjonsavtaleData, pensjonsavtaleData } = usePensjonsavtaleData(
		ident.ident,
		harPensjonavtaleBestilling(bestillingerFagsystemer),
	)

	const { loading: loadingPoppData, poppData } = usePoppData(
		ident.ident,
		harPoppBestilling(bestillingerFagsystemer),
	)

	const {
		loading: loadingDokarkivData,
		dokarkivData,
		error: dokarkivError,
	} = useDokarkivData(ident.ident, harDokarkivBestilling(bestillingerFagsystemer))

	const {
		loading: loadingHistarkData,
		histarkData,
		error: histarkError,
	} = useHistarkData(ident.ident, harHistarkBestilling(bestillingerFagsystemer))

	const { loading: loadingInstData, instData } = useInstData(
		ident.ident,
		harInstBestilling(bestillingerFagsystemer),
	)

	const { loading: loadingKdiData, kdiData } = useKdiData(
		ident.ident,
		harKdiBestilling(bestillingerFagsystemer),
	)

	const {
		loading: loadingArbeidssoekerregisteret,
		data: arbeidssoekerregisteretData,
		mutate: mutateArbeidssoekerregisteret,
	} = useArbeidssoekerregistrering(
		ident.ident,
		harArbeidssoekerregisteretBestilling(bestillingerFagsystemer),
	)

	const {
		loading: loadingArbeidsplassencvData,
		arbeidsplassencvData,
		error: arbeidsplassencvError,
	} = useArbeidsplassencvData(ident.ident, harArbeidsplassenBestilling(bestillingerFagsystemer))

	const {
		loading: loadingKelvinAapBehandlingStatus,
		kelvinAapData,
		error: kelvinAapBehandlingStatusError,
	} = useKelvinAapBehandlingStatus(ident.ident, harKelvinAapBestilling(bestillingerFagsystemer))

	const {
		loading: loadingOppfoelgingsvedtak14aData,
		oppfoelgingsvedtak14aData,
		error: errorOppfoelgingsvedtak14aData,
	} = useOppfoelgingsvedtak14a(
		ident.ident,
		harOppfoelgingsvedtak14aBestilling(bestillingerFagsystemer),
	)

	const { aktoerId, loading: loadingAktoerId } = usePdlAktoerId(
		ident.ident,
		harHenvendelseBestilling(bestillingerFagsystemer),
	)

	const { henvendelser, loading: loadingHenvendelser } = useHenvendelser(aktoerId)

	const { loading: loadingArenaData, arenaData } = useArenaData(
		ident.ident,
		harArenaBestilling(bestillingerFagsystemer) ||
			(harAaregBestilling(bestillingerFagsystemer) &&
				harSykemeldingBestilling(bestillingerFagsystemer)) ||
			ident?.master === 'PDL',
	)

	const { pensjonEnvironments } = usePensjonEnvironments()

	const { loading: loadingApData, data: apData } = useTransaksjonIdPensjon(
		ident.ident,
		harApBestilling(bestillingerFagsystemer),
	)

	const { loading: loadingUforetrygdData, data: uforetrygdData } = useTransaksjonIdData(
		ident.ident,
		'PEN_UT',
		harUforetrygdBestilling(bestillingerFagsystemer),
		pensjonEnvironments as any,
	)

	const { mockOppsett: afpOffentligData, loading: afpOffentligLoading } = useMockOppsett(
		pensjonEnvironments as any,
		ident.ident,
		harAfpOffentligBestilling(bestillingerFagsystemer),
	)

	const {
		loading: loadingSykemeldingData,
		data: sykemeldingData,
		rawData: sykemeldingRawData,
	} = useTransaksjonIdData(
		ident.ident,
		'SYKEMELDING',
		harSykemeldingBestilling(bestillingerFagsystemer),
	)

	const sykemeldingBestilling = SykemeldingPanel.filterValues(
		bestillingListe as any,
		ident.ident,
		sykemeldingRawData,
	) as any

	const { loading: loadingYrkesskadeData, data: yrkesskadeData } = useTransaksjonIdData(
		ident.ident,
		'YRKESSKADE',
		harYrkesskaderBestilling(bestillingerFagsystemer),
	)

	const {
		loading: loadingInntektsmeldingData,
		data: inntektsmeldingData,
		rawData: inntektsmeldingRawData,
	} = useTransaksjonIdData(
		ident.ident,
		'INNTKMELD',
		harInntektsmeldingBestilling(bestillingerFagsystemer),
	)

	const inntektsmeldingBestilling = InntektsmeldingVisning.filterValues(
		bestillingListe as any,
		ident.ident,
		inntektsmeldingRawData,
	) as any

	const { person: tenorData, loading: loadingTenorData } = useTenorIdent(
		ident?.master === 'PDL' ? ident.ident : null,
	)

	const { nomData, loading: loadingNom } = useNomData(ident.ident)

	const skjermingRef = useRef<any>(null)

	const gruppeIdenterAsync = useAsync(
		async () => DollyApi.getGruppeById(gruppeId),
		[DollyApi.getGruppeById],
	)
	const gruppeIdenter = gruppeIdenterAsync.value?.data?.identer?.map((person: any) => person.ident)

	const navigate = useNavigate()

	const timedOutFagsystemer = useTimedOutFagsystemer({
		data,
		ident,
		arbeidsforhold,
		poppData,
		tpDataForhold,
		apData,
		uforetrygdData,
		brregstub: data?.brregstub,
		instData,
		kdiData,
		yrkesskadeData,
		arbeidsplassencvData,
		arbeidsplassencvError,
		dokarkivData,
		histarkData,
		histarkError,
		udistub,
		udistubError,
		medl,
		medlError,
		loadingAareg,
		aaregError,
	})

	if (!data) {
		return null
	}

	const { inntektstub, brregstub, krrstub } = data

	const manglerData = <T,>(
		harBestilling: (fagsystemer: typeof bestillingerFagsystemer) => boolean,
		loadingData: boolean,
		fagsystemData: T | null | undefined,
		sjekkMangler?: (fagsystemData: T) => boolean,
	): boolean => {
		if (!harBestilling(bestillingerFagsystemer) || loadingData) {
			return false
		}
		if (!fagsystemData) {
			return true
		}
		return !!sjekkMangler?.(fagsystemData)
	}

	const manglerFagsystemdata = (): boolean => {
		const checks: boolean[] = [
			Array.isArray(krrstub) && krrstub.length === 0,
			harInntektstubBestilling(bestillingerFagsystemer) &&
				(!inntektstub || (Array.isArray(inntektstub) && inntektstub.length === 0)),
			!!(arbeidsforhold && sjekkManglerAaregData(arbeidsforhold) && visArbeidsforhold),
			manglerData(harPoppBestilling, loadingPoppData, poppData, sjekkManglerPensjonData),
			manglerData(harTpBestilling, loadingTpDataForhold, tpDataForhold, sjekkManglerTpData),
			manglerData(harApBestilling, loadingApData, apData, sjekkManglerApData),
			manglerData(
				harUforetrygdBestilling,
				loadingUforetrygdData,
				uforetrygdData,
				sjekkManglerUforetrygdData,
			),
			!!(brregstub && sjekkManglerBrregData(brregstub)),
			manglerData(harInstBestilling, loadingInstData, instData, sjekkManglerInstData),
			manglerData(harKdiBestilling, loadingKdiData, kdiData, sjekkManglerKdiData),
			manglerData(
				harYrkesskaderBestilling,
				loadingYrkesskadeData,
				yrkesskadeData,
				sjekkManglerYrkesskadeData,
			),
			manglerData(harUdistubBestilling, loadingUdistub, udistub, sjekkManglerUdiData),
			manglerData(
				harMedlBestilling,
				loadingMedl,
				medlError ? null : medl,
				(medlData) => !Array.isArray(medlData) || medlData.length === 0,
			),
			manglerData(
				harArbeidsplassenBestilling,
				loadingArbeidsplassencvData,
				arbeidsplassencvError ? null : arbeidsplassencvData,
			),
			manglerData(
				harOppfoelgingsvedtak14aBestilling,
				loadingOppfoelgingsvedtak14aData,
				oppfoelgingsvedtak14aData,
			),
			manglerData(
				harHenvendelseBestilling,
				loadingAktoerId || loadingHenvendelser,
				henvendelser,
				(henvendelseListe) => henvendelseListe.length === 0,
			),
			manglerData(
				harDokarkivBestilling,
				loadingDokarkivData,
				dokarkivData,
				sjekkManglerDokarkivData,
			),
		]

		return checks.some(Boolean)
	}

	const pdlRelatertPerson = () => {
		const relatertePersoner: any[] = []
		data.pdl?.hentPerson?.sivilstand
			?.filter((siv: any) =>
				['GIFT', 'REGISTRERT_PARTNER', 'SEPARERT', 'SEPARERT_PARTNER'].includes(siv?.type),
			)
			?.forEach((person: any) => {
				relatertePersoner.push({
					type: 'PARTNER',
					id: person.relatertVedSivilstand,
				})
			})
		data.pdlforvalter?.person?.sivilstand
			?.filter((siv: any) => siv?.type === 'SAMBOER')
			?.forEach((person: any) => {
				relatertePersoner.push({
					type: 'SAMBOER',
					id: person.relatertVedSivilstand,
				})
			})
		data.pdl?.hentPerson?.forelderBarnRelasjon
			?.filter((forelderBarn: any) =>
				['BARN', 'MOR', 'MEDMOR', 'FAR'].includes(forelderBarn?.relatertPersonsRolle),
			)
			?.forEach((person: any) => {
				relatertePersoner.push({
					type: person.relatertPersonsRolle,
					id: person.relatertPersonsIdent,
				})
			})
		data.pdl?.hentPerson?.foreldreansvar
			?.filter((foreldreansvar: any) => foreldreansvar.ansvarlig)
			?.forEach((person: any) => {
				relatertePersoner.push({
					type: 'ANSVARLIG',
					id: person.ansvarlig,
				})
			})
		data.pdl?.hentPerson?.vergemaalEllerFremtidsfullmakt
			?.filter((vergemaal: any) => vergemaal?.vergeEllerFullmektig?.motpartsPersonident)
			?.forEach((vergemaal: any) => {
				relatertePersoner.push({
					type: 'VERGE',
					id: vergemaal.vergeEllerFullmektig?.motpartsPersonident,
				})
			})
		data.pdlforvalter?.person?.fullmakt
			?.filter((fullmakt: any) => fullmakt?.motpartsPersonident)
			?.forEach((fullmakt: any) => {
				relatertePersoner.push({
					type: 'FULLMEKTIG',
					id: fullmakt.motpartsPersonident,
				})
			})
		data.pdl?.hentPerson?.kontaktinformasjonForDoedsbo
			?.filter((kontaktinfo: any) => kontaktinfo?.personSomKontakt?.identifikasjonsnummer)
			?.forEach((kontaktinfo: any) => {
				relatertePersoner.push({
					type: 'KONTAKTPERSON DØDSBO',
					id: kontaktinfo.personSomKontakt.identifikasjonsnummer,
				})
			})

		return relatertePersoner
	}

	const relatertePersoner = pdlRelatertPerson()?.filter((ident) => ident.id)
	const harPdlRelatertPerson = relatertePersoner?.length > 0

	const isLoadingFagsystemer =
		loadingNom ||
		loadingAareg ||
		loadingArbeidssoekerregisteret ||
		loadingArbeidsplassencvData ||
		loadingArenaData ||
		loadingApData ||
		loadingSkattekort ||
		loadingInstData ||
		loadingKdiData ||
		loadingKelvinAapBehandlingStatus ||
		loadingOppfoelgingsvedtak14aData ||
		loadingAktoerId ||
		loadingHenvendelser

	const isLoadingAlleFagsystemer =
		isLoadingFagsystemer ||
		loading?.krrstub ||
		loading?.inntektstub ||
		loading?.brregstub ||
		loadingMedl ||
		loadingUdistub ||
		loadingTpDataForhold ||
		loadingPoppData ||
		loadingUforetrygdData ||
		loadingInstData ||
		loadingYrkesskadeData ||
		loadingDokarkivData

	return (
		<ErrorBoundary>
			<div className="person-visning">
				<div className="person-visning_actions">
					{!iLaastGruppe && (
						<Button
							size="xsmall"
							variant="tertiary"
							icon={<PlusCircleIcon aria-hidden />}
							onClick={() => {
								const personData = { ...data }
								if (pdlforvalterPerson) {
									personData.pdlforvalter = pdlforvalterPerson
								}
								if (skjermingRef.current) {
									personData.skjermingsregister = skjermingRef.current
								}
								if (nomData) {
									personData.nomdata = nomData
								}
								if (arbeidsforhold) {
									personData.aareg = arbeidsforhold
								}
								if (arbeidssoekerregisteretData) {
									personData.arbeidssoekerregisteret = arbeidssoekerregisteretData
								}
								if (arenaData) {
									personData.arenaforvalteren = arenaData
								}
								if (apData) {
									personData.alderspensjon = apData
								}
								if (skattekortData) {
									personData.skattekort = skattekortData.flatMap((m: any) => m.data || [])
								}
								if (instData) {
									personData.instdata = instData
								}
								if (kdiData) {
									personData.instdataKdi = kdiData
								}
								if (kelvinAapData) {
									personData.kelvinAap = kelvinAapData
								}
								if (oppfoelgingsvedtak14aData) {
									personData.oppfoelgingsvedtak14a = oppfoelgingsvedtak14aData
								}
								if (henvendelser) {
									personData.henvendelser = henvendelser
								}
								personData.timedOutFagsystemer = timedOutFagsystemer
								leggTilPaaPerson(
									personData,
									bestillingListe,
									ident.master,
									getIdenttypeFraIdent(ident.ident),
									gruppeId,
									navigate,
								)
							}}
							loading={isLoadingFagsystemer}
						>
							Legg til / endre
						</Button>
					)}
					<GjenopprettPerson
						ident={ident}
						gruppeId={gruppeId}
						onGjenopprettDone={() => fetchDataFraFagsystemer(bestillinger)}
					/>
					{!iLaastGruppe && harPdlRelatertPerson && (
						<RelatertPersonImportButton
							gruppeId={gruppeId}
							relatertPersonIdenter={relatertePersoner}
							gruppeIdenter={gruppeIdenter}
							master={ident?.master}
						/>
					)}
					{bestillingIdListe?.length > 0 && (
						<>
							<OpprettMal id={ident?.ident} malType={malTyper.PERSON} />
							<BestillingSammendragDialog bestillinger={ident?.bestillinger} />
						</>
					)}
					{!iLaastGruppe && ident.master !== 'PDL' && (
						<SlettDialog action={slettPerson} loading={loading.slettPerson} slettType={'person'} />
					)}
					{!iLaastGruppe && ident.master === 'PDL' && (
						<FrigjoerButton slettPerson={slettPerson} loading={loading.slettPerson} />
					)}
				</div>
				{!isLoadingAlleFagsystemer && manglerFagsystemdata() && (
					<InfoCard data-color="info" size={'small'} style={{ marginBottom: '20px' }}>
						<InfoCard.Message icon={<InformationSquareFillIcon aria-hidden />}>
							Det ser ut til at denne personen har ufullstendige data fra ett eller flere
							fagsystemer. Forsøk å gjenopprette personen for å fikse dette, og ta eventuelt kontakt
							med Team Dolly dersom problemet vedvarer.
						</InfoCard.Message>
					</InfoCard>
				)}
				{ident.master === 'PDLF' && <PdlfVisning fagsystemData={data} loading={loading} />}
				{ident.master === 'PDL' && (
					<PdlVisning pdlData={data.pdl} fagsystemData={data} loading={loading} />
				)}
				<ErrorBoundary>
					<NavAnsattVisning
						nomData={nomData}
						nomLoading={loadingNom}
						ident={ident.ident}
						onSkjermingData={(data) => {
							skjermingRef.current = data
						}}
					/>
				</ErrorBoundary>
				{visArbeidsforhold && (
					<AaregVisning
						liste={arbeidsforhold}
						loading={loadingAareg}
						bestillingIdListe={bestillingIdListe}
						bestillinger={bestillingListe}
						tilgjengeligMiljoe={tilgjengeligMiljoe}
						timedOutFagsystemer={timedOutFagsystemer}
						onArbeidsforholdSlettet={iLaastGruppe ? undefined : () => muterArbeidsforhold()}
					/>
				)}
				<SigrunstubPensjonsgivendeVisning
					data={sigrunstubPensjonsgivendeInntekt}
					loading={loadingSigrunstubPensjonsgivendeInntekt}
					harBestilling={harSigrunstubPensjonsgivendeInntekt(bestillingerFagsystemer)}
				/>
				<SigrunstubSummertSkattegrunnlagVisning
					data={sigrunstubSummertSkattegrunnlag}
					loading={loadingSigrunstubSummertSkattegrunnlag}
					harBestilling={harSigrunstubSummertSkattegrunnlag(bestillingerFagsystemer)}
				/>
				<InntektstubVisning
					liste={inntektstub}
					loading={loading.inntektstub}
					harInntektstubBestilling={harInntektstubBestilling(bestillingerFagsystemer)}
				/>
				<InntektsmeldingVisning
					liste={inntektsmeldingData as any}
					ident={ident.ident}
					loading={loadingInntektsmeldingData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe || ''}
					bestillinger={
						harInntektsmeldingBestilling(bestillingerFagsystemer)
							? (inntektsmeldingBestilling as any)
							: null
					}
				/>
				<SkattekortVisning liste={skattekortData} loading={loadingSkattekort} />
				<ArbeidssoekerregisteretVisning
					key={ident.ident}
					data={arbeidssoekerregisteretData}
					loading={loadingArbeidssoekerregisteret}
					ident={ident.ident}
					onRefresh={mutateArbeidssoekerregisteret}
				/>
				<ArbeidsplassenVisning
					data={arbeidsplassencvData}
					loading={loadingArbeidsplassencvData}
					error={arbeidsplassencvError}
				/>
				<PensjonVisning
					data={poppData}
					loading={loadingPoppData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
				/>
				<PensjonsavtaleVisning
					data={pensjonsavtaleData}
					loading={loadingPensjonsavtaleData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
				/>
				<TpVisning
					data={tpDataForhold}
					loading={loadingTpDataForhold}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
					ident={ident.ident}
				/>
				<AlderspensjonVisning
					data={apData}
					loading={loadingApData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
					ident={ident.ident}
				/>
				<UforetrygdVisning
					data={uforetrygdData}
					loading={loadingUforetrygdData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
				/>
				<AfpOffentligVisning
					data={afpOffentligData}
					loading={afpOffentligLoading}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe || ''}
				/>
				<KelvinAapVisning
					data={kelvinAapData}
					loading={loadingKelvinAapBehandlingStatus}
					harKelvinAapBestilling={harKelvinAapBestilling(bestillingerFagsystemer)}
				/>
				<Oppfoelgingsvedtak14aVisning
					data={oppfoelgingsvedtak14aData}
					loading={loadingOppfoelgingsvedtak14aData}
					harBestilling={harOppfoelgingsvedtak14aBestilling(bestillingerFagsystemer)}
				/>
				<ArenaVisning
					data={arenaData}
					bestillingIdListe={bestillingIdListe}
					loading={loadingArenaData}
					ident={ident}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
					harArenaBestilling={harArenaBestilling(bestillingerFagsystemer)}
				/>
				<SykemeldingPanel
					ident={ident}
					data={(sykemeldingData as any) || ([] as any)}
					loading={loadingSykemeldingData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe || ''}
					bestillinger={
						harSykemeldingBestilling(bestillingerFagsystemer)
							? (sykemeldingBestilling as any)
							: null
					}
				/>
				<YrkesskaderVisning data={yrkesskadeData as any} loading={loadingYrkesskadeData} />
				<BrregVisning data={brregstub} loading={loading.brregstub} />
				<InstVisning
					data={instData}
					loading={loadingInstData}
					bestillingIdListe={bestillingIdListe}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
				/>
				<KdiVisning
					data={kdiData}
					loading={loadingKdiData}
					harKdiBestilling={harKdiBestilling(bestillingerFagsystemer)}
				/>
				<KrrVisning data={krrstub} loading={loading.krrstub} />
				<MedlVisning data={medl} timedOutFagsystemer={timedOutFagsystemer} />
				<UdiVisning
					data={UdiVisning.filterValues(udistub, bestilling?.bestilling?.udistub)}
					loading={loadingUdistub}
					timedOutFagsystemer={timedOutFagsystemer}
				/>
				<DokarkivVisning
					data={dokarkivData}
					bestillingIdListe={bestillingIdListe}
					loading={loadingDokarkivData}
					tilgjengeligMiljoe={tilgjengeligMiljoe}
				/>
				<HistarkVisning data={histarkData} loading={loadingHistarkData} ident={ident.ident} />
				<HenvendelseVisning
					data={henvendelser}
					loading={loadingAktoerId || loadingHenvendelser}
					harBestilling={harHenvendelseBestilling(bestillingerFagsystemer)}
				/>
				<SkatteetatenVisning
					data={tenorData?.data?.data?.dokumentListe?.find((dokument: any) =>
						dokument.identifikator?.includes(ident.ident),
					)}
					loading={loadingTenorData}
				/>
				<PersonMiljoeinfo
					bankIdBruker={brukertype === 'BANKID'}
					ident={ident.ident}
					miljoe={tilgjengeligMiljoe || ''}
				/>
				<PdlPersonMiljoeInfo
					bankIdBruker={brukertype === 'BANKID'}
					ident={ident.ident}
					miljoe={tilgjengeligMiljoe || ''}
				/>
				<HendelseIdPersonMiljoeInfo ident={ident.ident} relatertePersoner={relatertePersoner} />
				<TidligereBestillinger ids={ident.bestillingId} erOrg={false} />
				<BeskrivelseConnector ident={ident} closeDialog={() => {}} />
			</div>
		</ErrorBoundary>
	)
}

export default PersonVisning
