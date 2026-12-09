import { BodyLong, ExpansionCard, HStack, Show } from '@navikt/ds-react'
import { SparklesIcon } from '@navikt/aksel-icons'
import { HJEM_IKON_STOERRELSE } from '@/pages/hjem/HjemBoks'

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
