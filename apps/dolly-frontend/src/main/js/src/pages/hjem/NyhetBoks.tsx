import { BodyLong, ExpansionCard, HStack, Show } from '@navikt/ds-react'
import { SparklesIcon } from '@navikt/aksel-icons'
import { HJEM_IKON_STOERRELSE } from '@/pages/hjem/HjemBoks'
import { useSisteNyhet } from '@/utils/hooks/useDollyNyheter'

export const NyhetBoks = () => {
	const { nyhet } = useSisteNyhet()

	if (!nyhet) {
		return null
	}

	return (
		<ExpansionCard aria-label="Nyhet fra Team Dolly" data-color="meta-purple">
			<ExpansionCard.Header>
				<HStack gap="space-16" align="center" wrap={false}>
					<Show>
						<SparklesIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />
					</Show>
					<div>
						<ExpansionCard.Title as="h2">{nyhet.title}</ExpansionCard.Title>
						<ExpansionCard.Description>{nyhet.beskrivelse}</ExpansionCard.Description>
					</div>
				</HStack>
			</ExpansionCard.Header>
			<ExpansionCard.Content>
				<BodyLong style={{ whiteSpace: 'pre-line' }}>{nyhet.message}</BodyLong>
			</ExpansionCard.Content>
		</ExpansionCard>
	)
}
