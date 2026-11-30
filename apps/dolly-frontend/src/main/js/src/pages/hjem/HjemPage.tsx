import { HGrid, VStack } from '@navikt/ds-react'
import { MineGrupperBoks } from '@/pages/hjem/MineGrupperBoks'
import { Velkomstboks } from '@/pages/hjem/Velkomstboks'
import {
	DokumentasjonLenke,
	MinePersonerBoks,
	NyhetBoks,
	SoekIDollyBoks,
	SoekITenorBoks,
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
			<HGrid columns={{ xs: 1, md: 2 }} gap="space-24">
				<SoekIDollyBoks />
				<SoekITenorBoks />
			</HGrid>
			<StatistikkBoks />
			{/*<DokumentasjonLenke />*/}
		</VStack>
	)
}
