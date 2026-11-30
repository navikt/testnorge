import { Link as RouterLink } from 'react-router'
import { BodyLong, BodyShort, Button, ExpansionCard, HStack, Link, Show } from '@navikt/ds-react'
import {
	BarChartIcon,
	BookIcon,
	MagnifyingGlassIcon,
	SilhouetteIcon,
	SparklesIcon,
} from '@navikt/aksel-icons'
import { HJEM_IKON_STOERRELSE, HjemBoks } from '@/pages/hjem/HjemBoks'

export const NyhetBoks = () => (
	<ExpansionCard aria-label="Nyhet fra Team Dolly" data-color="meta-purple">
		<ExpansionCard.Header>
			<HStack gap="space-16" align="center" wrap={false}>
				<Show>
					<SparklesIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />
				</Show>
				<div>
					<ExpansionCard.Title as="h2">Nyhet: Statistikk over bruk av Dolly</ExpansionCard.Title>
					<ExpansionCard.Description>
						På den nye statistikk-siden vår får du en oversikt over alle bestillingene du har gjort
						i Dolly.
					</ExpansionCard.Description>
				</div>
			</HStack>
		</ExpansionCard.Header>
		<ExpansionCard.Content>
			<BodyLong>
				Den ferskeste oppdateringen kom i går - under brukermenyen øverst til høyre finner du nå to
				nye valg: Mine maler og Min statistikk. Administrasjon av maler lå tidligere under Min side,
				men har nå fått sin egen side for bedre tilgjengelighet. Min statistikk er derimot helt ny,
				og her får du en oversikt over alle bestillingene du har gjort i Dolly, inkl. import fra
				Tenor og fagsystemene du har bestilt identer mot.
			</BodyLong>
		</ExpansionCard.Content>
	</ExpansionCard>
)

export const MinePersonerBoks = () => (
	<HjemBoks
		tittel="Mine personer"
		ikon={<SilhouetteIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
	>
		<BodyShort textColor="subtle">Innhold kommer.</BodyShort>
	</HjemBoks>
)

export const SoekIDollyBoks = () => (
	<HjemBoks
		tittel="Søk i Dolly"
		ikon={<MagnifyingGlassIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
		handlinger={
			<Button as={RouterLink} to="/dollysoek" variant="secondary" size="small">
				Gå til søk i Dolly
			</Button>
		}
	>
		<BodyShort textColor="subtle">
			Du har tilgang på alle personer som er opprettet i Dolly. Ser du etter en person med
			spesifikke egenskaper som kan gjenbrukes, kan du søke etter den her.
		</BodyShort>
	</HjemBoks>
)

export const SoekITenorBoks = () => (
	<HjemBoks
		tittel="Søk i Tenor (Test-Norge)"
		ikon={<MagnifyingGlassIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
		handlinger={
			<Button as={RouterLink} to="/tenorpersoner" variant="secondary" size="small">
				Gå til søk i Tenor
			</Button>
		}
	>
		<BodyShort textColor="subtle">
			Du kan importere personer fra Test-Norge til gruppene dine i Dolly. Søk etter personer med de
			egenskapene du er ute etter, og legg evt. til ekstra egenskaper når personen importeres.
		</BodyShort>
	</HjemBoks>
)

export const StatistikkBoks = () => (
	<HjemBoks
		tittel="Min statistikk"
		ikon={<BarChartIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
		background={'accent-soft'}
		borderColor={'accent-subtle'}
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
