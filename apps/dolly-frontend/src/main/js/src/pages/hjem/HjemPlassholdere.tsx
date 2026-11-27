import { Link as RouterLink } from 'react-router'
import { BodyLong, BodyShort, Button, ExpansionCard, HStack, Link } from '@navikt/ds-react'
import {
	BarChartIcon,
	BookIcon,
	MagnifyingGlassIcon,
	MegaphoneIcon,
	SilhouetteIcon,
} from '@navikt/aksel-icons'
import { HjemBoks } from '@/pages/hjem/HjemBoks'

const IKON_STOERRELSE = '1.75rem'

export const NyhetBoks = () => (
	<ExpansionCard aria-label="Nyhet fra Team Dolly" size="small">
		<ExpansionCard.Header>
			<HStack gap="space-8" align="center" wrap={false}>
				<MegaphoneIcon aria-hidden fontSize={IKON_STOERRELSE} />
				<ExpansionCard.Title as="h2" size="small">
					Nyhet fra Team Dolly
				</ExpansionCard.Title>
			</HStack>
		</ExpansionCard.Header>
		<ExpansionCard.Content>
			<BodyLong>Her kommer siste nytt fra teamet.</BodyLong>
		</ExpansionCard.Content>
	</ExpansionCard>
)

export const MinePersonerBoks = () => (
	<HjemBoks tittel="Mine personer" ikon={<SilhouetteIcon aria-hidden fontSize={IKON_STOERRELSE} />}>
		<BodyShort textColor="subtle">Innhold kommer.</BodyShort>
	</HjemBoks>
)

export const SoekIDollyBoks = () => (
	<HjemBoks
		tittel="Søk i Dolly"
		ikon={<MagnifyingGlassIcon aria-hidden fontSize={IKON_STOERRELSE} />}
		handlinger={
			<Button as={RouterLink} to="/dollysoek" variant="secondary" size="small">
				Gå til søk i Dolly
			</Button>
		}
	>
		<BodyShort textColor="subtle">Forklaring kommer.</BodyShort>
	</HjemBoks>
)

export const SoekITenorBoks = () => (
	<HjemBoks
		tittel="Søk i Tenor"
		ikon={<MagnifyingGlassIcon aria-hidden fontSize={IKON_STOERRELSE} />}
		handlinger={
			<Button as={RouterLink} to="/tenorpersoner" variant="secondary" size="small">
				Gå til søk i Tenor
			</Button>
		}
	>
		<BodyShort textColor="subtle">Forklaring kommer.</BodyShort>
	</HjemBoks>
)

export const StatistikkBoks = () => (
	<HjemBoks
		tittel="Min statistikk"
		ikon={<BarChartIcon aria-hidden fontSize={IKON_STOERRELSE} />}
		handlinger={
			<Button as={RouterLink} to="/statistikk" variant="secondary" size="small">
				Se all statistikk
			</Button>
		}
	>
		<BodyShort textColor="subtle">Utdrag fra statistikken kommer.</BodyShort>
	</HjemBoks>
)

export const DokumentasjonLenke = () => (
	<HStack gap="space-8" align="center" justify="center">
		<BookIcon aria-hidden fontSize="1.5rem" />
		<Link
			href="https://navikt.github.io/testnorge/testnav/latest/index.html"
			target="_blank"
			rel="noopener noreferrer"
		>
			Les brukerdokumentasjonen for Dolly (åpnes i ny fane)
		</Link>
	</HStack>
)
