import { HGrid, VStack } from '@navikt/ds-react'
import { Velkomstboks } from '@/pages/hjem/Velkomstboks'
import { DokumentasjonLenker } from '@/pages/hjem/DokumentasjonLenker'
import { NyhetBoks } from '@/pages/hjem/NyhetBoks'
import { MinePersonerBoks } from '@/pages/hjem/MinePersonerBoks'
import { SoekEtterPersonerBoks } from '@/pages/hjem/SoekEtterPersonerBoks'
import { StatistikkBoks } from '@/pages/hjem/StatistikkBoks'

const HjemPage = () => (
	<VStack gap="space-24" marginBlock="space-0 space-24">
		<Velkomstboks />
		<DokumentasjonLenker />
		<NyhetBoks />
		<HGrid columns={{ xs: 1, lg: '3fr 2fr' }} gap="space-24">
			<MinePersonerBoks />
			<SoekEtterPersonerBoks />
		</HGrid>
		<StatistikkBoks />
	</VStack>
)

export default HjemPage
