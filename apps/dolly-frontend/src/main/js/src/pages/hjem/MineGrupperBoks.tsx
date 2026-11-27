import { Link as RouterLink } from 'react-router'
import styled from 'styled-components'
import {
	BodyShort,
	Box,
	Button,
	Detail,
	ErrorMessage,
	Heading,
	HStack,
	Skeleton,
	VStack,
} from '@navikt/ds-react'
import { ChevronRightIcon, PersonGroupIcon, PlusIcon } from '@navikt/aksel-icons'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { Gruppe, useGrupper } from '@/utils/hooks/useGruppe'
import useBoolean from '@/utils/hooks/useBoolean'
import { OpprettGruppeDialog } from '@/pages/hjem/OpprettGruppeDialog'

const ANTALL_GRUPPER = 3

const GruppeListe = styled.ul`
	list-style: none;
	margin: 0;
	padding: 0;
	border-top: 1px solid var(--ax-border-neutral-subtle);
`

const GruppeLenke = styled(RouterLink)`
	display: flex;
	align-items: center;
	gap: var(--ax-space-12);
	padding: var(--ax-space-12) var(--ax-space-8);
	border-bottom: 1px solid var(--ax-border-neutral-subtle);
	color: var(--ax-text-neutral);
	text-decoration: none;

	&:hover {
		background-color: var(--ax-bg-accent-moderate-hover);
	}

	&:focus-visible {
		outline: 3px solid var(--ax-border-focus);
		outline-offset: -3px;
	}
`

const GruppeNavn = styled.span`
	flex: 1;
	min-width: 0;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
`

const antallPersonerTekst = (antall: number) => (antall === 1 ? '1 person' : `${antall} personer`)

const GruppeRad = ({ gruppe }: { gruppe: Gruppe }) => (
	<li>
		<GruppeLenke to={`/gruppe/${gruppe.id}`}>
			<Detail textColor="subtle">#{gruppe.id}</Detail>
			<GruppeNavn>
				<BodyShort as="span" weight="semibold">
					{gruppe.navn}
				</BodyShort>
			</GruppeNavn>
			<Detail textColor="subtle">{antallPersonerTekst(gruppe.antallIdenter)}</Detail>
			<ChevronRightIcon aria-hidden fontSize="1.25rem" />
		</GruppeLenke>
	</li>
)

const SisteGrupper = () => {
	const { currentBruker } = useCurrentBruker()
	const brukerId = currentBruker?.representererTeam?.brukerId ?? currentBruker?.brukerId
	const { grupper, loading, error } = useGrupper(0, ANTALL_GRUPPER, brukerId)

	if (loading) {
		return (
			<VStack gap="space-8">
				{Array.from({ length: ANTALL_GRUPPER }, (_, index) => (
					<Skeleton key={index} variant="rectangle" height="2.5rem" />
				))}
			</VStack>
		)
	}

	if (error) {
		return <ErrorMessage showIcon>Klarte ikke å hente gruppene dine.</ErrorMessage>
	}

	const sisteGrupper = grupper?.contents?.slice(0, ANTALL_GRUPPER) ?? []

	if (sisteGrupper.length === 0) {
		return <BodyShort textColor="subtle">Du har ingen grupper ennå.</BodyShort>
	}

	return (
		<GruppeListe aria-label="Sist opprettede grupper">
			{sisteGrupper.map((gruppe) => (
				<GruppeRad key={gruppe.id} gruppe={gruppe} />
			))}
		</GruppeListe>
	)
}

export const MineGrupperBoks = () => {
	const [visOpprettGruppe, apneOpprettGruppe, lukkOpprettGruppe] = useBoolean(false)

	return (
		<Box
			as="section"
			aria-labelledby="mine-grupper-tittel"
			background="default"
			padding="space-20"
			borderRadius="8"
			borderWidth="1"
			borderColor="neutral-subtle"
		>
			<VStack gap="space-16" height="100%">
				<HStack gap="space-8" align="center">
					<PersonGroupIcon aria-hidden fontSize="1.75rem" />
					<Heading level="2" size="small" id="mine-grupper-tittel">
						Mine grupper
					</Heading>
				</HStack>
				<BodyShort>
					Grupper samler testpersonene du oppretter eller importerer, slik at du holder orden på
					dem.
				</BodyShort>
				<SisteGrupper />
				<HStack gap="space-8" marginBlock="auto space-0" paddingBlock="space-8 space-0">
					<Button as={RouterLink} to="/gruppe" variant="secondary" size="small">
						Se alle grupper
					</Button>
					<Button
						variant="primary"
						size="small"
						icon={<PlusIcon aria-hidden />}
						onClick={apneOpprettGruppe}
					>
						Opprett ny gruppe
					</Button>
				</HStack>
			</VStack>
			{visOpprettGruppe && <OpprettGruppeDialog onClose={lukkOpprettGruppe} />}
		</Box>
	)
}
