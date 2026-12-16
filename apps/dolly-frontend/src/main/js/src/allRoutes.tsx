import React from 'react'
import { Navigate } from 'react-router'
import GruppeConnector from './pages/gruppe/GruppeConnector'
import { lazyWithPreload } from './utils/lazyWithPreload'
import { Bestillingsveileder } from '@/components/bestillingsveileder/Bestillingsveileder'

const OrganisasjonTenorSoekPage = lazyWithPreload(
	() => import('@/pages/organisasjoner/OrganisasjonTenorSoek/OrganisasjonTenorSoekPage'),
)
const HjemPage = lazyWithPreload(() => import('@/pages/hjem/HjemPage'))
const NyansettelserPage = lazyWithPreload(() => import('@/pages/nyansettelser/NyansettelserPage'))
const GruppeOversikt = lazyWithPreload(() => import('@/pages/gruppeOversikt/GruppeOversikt'))
const Organisasjon = lazyWithPreload(() => import('@/pages/organisasjoner/Organisasjoner'))
const MineMalerPage = lazyWithPreload(() => import('@/pages/maler/MineMalerPage'))
const MinStatistikkPage = lazyWithPreload(() => import('@/pages/statistikk/MinStatistikkPage'))
const Endringsmelding = lazyWithPreload(() => import('@/pages/endringsmelding/Endringsmelding'))
const DollySoekPage = lazyWithPreload(() => import('@/pages/dollySoek/DollySoekPage'))
const TenorSoekPage = lazyWithPreload(() => import('@/pages/tenorSoek/TenorSoekPage'))
const OrgtilgangPage = lazyWithPreload(() => import('@/pages/adminPages/Orgtilgang/OrgtilgangPage'))
const LevendeArbeidsforholdPage = lazyWithPreload(
	() => import('@/pages/adminPages/Levendearbeidsforhold/AppstyringPage'),
)
const InfostripePage = lazyWithPreload(
	() => import('@/pages/adminPages/dollyInfostriper/DollyInfostripePage'),
)
const NyheterPage = lazyWithPreload(
	() => import('@/pages/adminPages/dollyNyheter/DollyNyheterPage'),
)
const ApiOversiktPage = lazyWithPreload(() => import('@/pages/apiOversikt/ApiOversiktPage'))
const TeamOversiktPage = lazyWithPreload(() => import('@/pages/teamOversikt/TeamOversiktPage'))
const IdentValidatorPage = lazyWithPreload(
	() => import('@/pages/identvalidator/IdentvalidatorPage'),
)
const DashboardPage = lazyWithPreload(() => import('@/pages/adminPages/Dashboard/DashboardPage'))
const BrukeradferdPage = lazyWithPreload(
	() => import('@/pages/adminPages/Brukeradferd/BrukeradferdPage'),
)

const GruppeBreadcrumb = (props: any) => <span>Gruppe #{props.params?.gruppeId}</span>

const allRoutes = [
	{
		path: '/',
		handle: {
			crumb: () => 'Hjem',
		},
		element: HjemPage,
	},
	{
		path: '/gruppe',
		handle: {
			crumb: () => 'Personer',
		},
		element: GruppeOversikt,
	},
	{
		path: '/gruppe/:gruppeId',
		handle: {
			crumb: GruppeBreadcrumb,
		},
		element: GruppeConnector,
	},
	{
		path: '/gruppe/:gruppeId/bestilling/:personId',
		handle: {
			crumb: () => 'Legg til/endre',
		},
		element: Bestillingsveileder,
	},
	{
		path: '/gruppe/:gruppeId/bestilling',
		handle: {
			crumb: () => 'Opprett personer',
		},
		element: Bestillingsveileder,
	},
	{
		path: '/bestilling',
		handle: {
			crumb: () => 'Opprett personer',
		},
		element: Bestillingsveileder,
	},
	{
		path: '/organisasjoner',
		handle: {
			crumb: () => 'Organisasjoner',
		},
		element: Organisasjon,
	},
	{
		path: '/tenororganisasjoner',
		handle: {
			crumb: () => 'Søk etter organisasjoner i Tenor',
		},
		element: OrganisasjonTenorSoekPage,
	},
	{
		path: '/organisasjoner/bestilling',
		handle: {
			crumb: () => 'Opprett organisasjon',
		},
		element: Bestillingsveileder,
	},
	{
		path: '/minside',
		handle: { crumb: () => 'Mine maler' },
		element: () => <Navigate to="/maler" replace />,
	},
	{ path: '/maler', handle: { crumb: () => 'Mine maler' }, element: MineMalerPage },
	{ path: '/statistikk', handle: { crumb: () => 'Min statistikk' }, element: MinStatistikkPage },
	{
		path: '/dollysoek',
		handle: { crumb: () => 'Søk i Dolly' },
		element: DollySoekPage,
	},
	{
		path: '/tenorpersoner',
		handle: { crumb: () => 'Søk etter personer i Tenor' },
		element: TenorSoekPage,
	},
	{
		path: '/importer',
		handle: { crumb: () => 'Importer' },
		element: Bestillingsveileder,
	},
	{
		path: '/endringsmelding',
		handle: { crumb: () => 'Endringsmelding' },
		element: Endringsmelding,
	},
	{
		path: '/orgtilgang',
		handle: { crumb: () => 'Organisasjon-tilgang' },
		element: OrgtilgangPage,
	},
	{
		path: '/levendearbeidsforhold',
		handle: { crumb: () => 'Levende arbeidsforhold' },
		element: LevendeArbeidsforholdPage,
	},
	{
		path: '/infostriper',
		handle: { crumb: () => 'Dolly infostriper' },
		element: InfostripePage,
	},
	{
		path: '/nyheter',
		handle: { crumb: () => 'Administrer nyheter' },
		element: NyheterPage,
	},
	{
		path: '/dashboard',
		handle: { crumb: () => 'Dashboard' },
		element: DashboardPage,
	},
	{
		path: '/brukeradferd',
		handle: { crumb: () => 'Brukeradferd' },
		element: BrukeradferdPage,
	},
	{
		path: '/nyansettelser',
		handle: { crumb: () => 'Nyansettelser' },
		element: NyansettelserPage,
	},
	{
		path: '/oversikt',
		handle: { crumb: () => 'API-oversikt' },
		element: ApiOversiktPage,
	},
	{
		path: '/team',
		handle: { crumb: () => 'Team-oversikt' },
		element: TeamOversiktPage,
	},
	{
		path: '/identvalidator',
		handle: { crumb: () => 'Valider identer' },
		element: IdentValidatorPage,
	},
]

export const preloadComponentOnRoute = (path: string) => {
	const matchingRoute: any = allRoutes.find((route) => route.path === path)

	matchingRoute?.element?.preload?.()
}

export default allRoutes
