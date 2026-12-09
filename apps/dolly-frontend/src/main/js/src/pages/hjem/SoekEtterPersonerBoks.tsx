import { Link as RouterLink } from 'react-router'
import { LinkCard, VStack } from '@navikt/ds-react'
import { MagnifyingGlassIcon } from '@navikt/aksel-icons'
import { HJEM_IKON_STOERRELSE, HjemBoks } from '@/pages/hjem/HjemBoks'

export const SoekEtterPersonerBoks = () => (
	<HjemBoks
		tittel="Søk etter personer"
		ikon={<MagnifyingGlassIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
		background="brand-beige-moderate"
		borderColor="brand-beige-subtle"
	>
		<VStack gap="space-16">
			<LinkCard>
				<LinkCard.Title>
					<LinkCard.Anchor asChild>
						<RouterLink to="/dollysoek">Søk i Dolly</RouterLink>
					</LinkCard.Anchor>
				</LinkCard.Title>
				<LinkCard.Description>
					Du har tilgang på alle personer som er opprettet i Dolly. Ser du etter en person med
					spesifikke egenskaper som kan gjenbrukes, kan du søke etter den her.
				</LinkCard.Description>
			</LinkCard>
			<LinkCard>
				<LinkCard.Title>
					<LinkCard.Anchor asChild>
						<RouterLink to="/tenorpersoner">Søk i Tenor (Test-Norge)</RouterLink>
					</LinkCard.Anchor>
				</LinkCard.Title>
				<LinkCard.Description>
					Du kan importere personer fra Test-Norge til gruppene dine i Dolly. Søk etter personer med
					de egenskapene du er ute etter, og legg evt. til ekstra egenskaper.
				</LinkCard.Description>
			</LinkCard>
		</VStack>
	</HjemBoks>
)
