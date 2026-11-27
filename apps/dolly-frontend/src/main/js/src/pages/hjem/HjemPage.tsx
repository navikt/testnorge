import { HGrid } from '@navikt/ds-react'
import { MineGrupperBoks } from '@/pages/hjem/MineGrupperBoks'

export default () => {
	return (
		<>
			<h1>Hjem</h1>
			<HGrid columns={{ xs: 1, md: 3 }} gap="space-24">
				<MineGrupperBoks />
			</HGrid>
		</>
	)
}
