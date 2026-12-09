import { useMemo } from 'react'
import { Link as RouterLink } from 'react-router'
import { BodyShort, Button, ErrorMessage, Heading, HGrid, Skeleton, VStack } from '@navikt/ds-react'
import { BarChartIcon, ChevronRightIcon } from '@navikt/aksel-icons'
import '@/pages/adminPages/Dashboard/dashboardHighchartsSetup'
import { DashboardChartPanel } from '@/pages/adminPages/Dashboard/dashboardSharedComponents'
import { MONTH_SCOPE_LAST_12 } from '@/pages/adminPages/Dashboard/dashboardUtils'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { useBrukerBestillingerOversikt } from '@/utils/hooks/useBrukerStatistikk'
import { createSammendragChartOptions } from '@/pages/statistikk/brukerStatistikkChartOptions'
import {
	filterMaanedPunkter,
	harAktivitet,
	type MaanedPunkt,
	toMaanedPunkter,
} from '@/pages/statistikk/brukerStatistikkUtils'
import { HJEM_IKON_STOERRELSE, HjemBoks } from '@/pages/hjem/HjemBoks'

type Telling = 'nyePersoner' | 'nyeBestillinger' | 'gjenopprettinger'

const sum = (punkter: MaanedPunkt[], felt: Telling) =>
	punkter.reduce((total, punkt) => total + punkt[felt], 0)

const Noekkeltall = ({ label, verdi }: { label: string; verdi: number }) => (
	<VStack gap="space-0">
		<BodyShort size="small" textColor="subtle">
			{label}
		</BodyShort>
		<Heading as="p" size="large">
			{verdi.toLocaleString('nb-NO')}
		</Heading>
	</VStack>
)

const Sammendrag = () => {
	const { currentBruker } = useCurrentBruker()
	const eierId = currentBruker?.representererTeam?.brukerId ?? currentBruker?.brukerId
	const { bestillingerOversikt, loadingBestillingerOversikt, bestillingerOversiktError } =
		useBrukerBestillingerOversikt(eierId)

	const sisteTolvMaaneder = useMemo(
		() => filterMaanedPunkter(toMaanedPunkter(bestillingerOversikt), MONTH_SCOPE_LAST_12),
		[bestillingerOversikt],
	)

	if (loadingBestillingerOversikt) {
		return <Skeleton variant="rectangle" height="200px" />
	}

	if (bestillingerOversiktError) {
		return <ErrorMessage showIcon>Klarte ikke å hente statistikken din.</ErrorMessage>
	}

	if (!sisteTolvMaaneder.some(harAktivitet)) {
		return (
			<BodyShort textColor="subtle">
				Du har ingen bestillinger de siste 12 månedene. Statistikken vises her når du har opprettet
				eller importert personer.
			</BodyShort>
		)
	}

	return (
		<HGrid columns={{ xs: 1, md: 'minmax(0, 1fr) minmax(0, 3fr)' }} gap="space-24" align="center">
			<VStack gap="space-12">
				{/*<BodyShort size="small" weight="semibold">*/}
				{/*	Siste 12 måneder*/}
				{/*</BodyShort>*/}
				<Noekkeltall label="Nye personer" verdi={sum(sisteTolvMaaneder, 'nyePersoner')} />
				<Noekkeltall label="Nye bestillinger" verdi={sum(sisteTolvMaaneder, 'nyeBestillinger')} />
				<Noekkeltall label="Gjenopprettinger" verdi={sum(sisteTolvMaaneder, 'gjenopprettinger')} />
			</VStack>
			<DashboardChartPanel
				options={createSammendragChartOptions(sisteTolvMaaneder)}
				ariaLabel="Nye personer per måned de siste 12 månedene"
			/>
		</HGrid>
	)
}

export const StatistikkBoks = () => (
	<HjemBoks
		tittel="Min statistikk (siste 12 måneder)"
		ikon={<BarChartIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
		background={'accent-moderate'}
		borderColor={'accent-subtle'}
		handlingerAlign="end"
		handlinger={
			<Button
				as={RouterLink}
				to="/statistikk"
				variant="tertiary"
				size="small"
				icon={<ChevronRightIcon aria-hidden />}
				iconPosition="right"
			>
				Se all statistikk
			</Button>
		}
	>
		<Sammendrag />
	</HjemBoks>
)
