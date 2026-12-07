import { HGrid, VStack } from '@navikt/ds-react'
import { Velkomstboks } from '@/pages/hjem/Velkomstboks'
import { DokumentasjonLenke, NyhetBoks, SoekEtterPersonerBoks } from '@/pages/hjem/HjemPlassholdere'
import { MinePersonerBoks } from '@/pages/hjem/MinePersonerBoks'
import { StatistikkBoks } from '@/pages/hjem/StatistikkBoks'

export default () => {
	return (
		<VStack gap="space-24" style={{ marginBottom: 'var(--ax-space-24)' }}>
			<Velkomstboks />
			<NyhetBoks />
			<HGrid columns={{ xs: 1, lg: '3fr 2fr' }} gap="space-24">
				<MinePersonerBoks />
				<SoekEtterPersonerBoks />
			</HGrid>
			<StatistikkBoks />
			{/*<DokumentasjonLenke />*/}
		</VStack>
	)
}
