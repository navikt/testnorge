import { HGrid, VStack } from '@navikt/ds-react'
import Navigering from '@/pages/gruppeOversikt/Navigering'
import { MineGrupperBoks } from '@/pages/hjem/MineGrupperBoks'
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
		<VStack gap="space-24">
			<h1>Hjem</h1>
			<Navigering stor />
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
			<DokumentasjonLenke />
		</VStack>
	)
}
