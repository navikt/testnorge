import { MalType } from '@/pages/maler/Maloversikt'
import { SoekMalType, SoekMalTyper } from '@/components/ui/soekMaler/soekMalTyper'
import { SoekMalPathGroups } from '@/components/ui/soekMaler/SoekMalVisning'
import { tenorSoekMalPathGroups } from '@/pages/tenorSoek/soekFormTabs/soekFormPaths'
import { dollySoekMalLabel, dollySoekMalPathGroups } from '@/pages/dollySoek/paths'

interface SoekMalConfig {
	soekType: SoekMalType
	navn: string
	pathGroups: SoekMalPathGroups
	getLabel?: (path: string, heading: string) => string
}

export const getSoekMalConfig = (type: string): SoekMalConfig | null => {
	switch (type) {
		case MalType.TENORSOEK:
			return {
				soekType: SoekMalTyper.TENOR,
				navn: 'Tenor-søk',
				pathGroups: tenorSoekMalPathGroups,
			}
		case MalType.DOLLYSOEK:
			return {
				soekType: SoekMalTyper.DOLLY,
				navn: 'Dolly-søk',
				pathGroups: dollySoekMalPathGroups,
				getLabel: dollySoekMalLabel,
			}
		default:
			return null
	}
}
