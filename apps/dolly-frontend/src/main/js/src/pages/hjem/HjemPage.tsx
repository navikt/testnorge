import { HGrid, VStack } from '@navikt/ds-react'
import { MineGrupperBoks } from '@/pages/hjem/MineGrupperBoks'
import { Velkomstboks } from '@/pages/hjem/Velkomstboks'
import {
	DokumentasjonLenke,
	MinePersonerBoks,
	NyhetBoks,
	SoekEtterPersonerBoks,
	StatistikkBoks,
} from '@/pages/hjem/HjemPlassholdere'

export default () => {
	return (
		<VStack gap="space-24" style={{ marginBottom: 'var(--ax-space-24)' }}>
			<Velkomstboks />
			<NyhetBoks />
			<HGrid columns={{ xs: 1, md: 2 }} gap="space-24">
				<MineGrupperBoks />
				<MinePersonerBoks />
			</HGrid>
			<SoekEtterPersonerBoks />
			<StatistikkBoks />
			{/*<DokumentasjonLenke />*/}
		</VStack>
	)
}
