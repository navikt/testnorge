import * as _ from 'lodash-es'
import { fjernTommeVerdier } from '@/components/ui/soekMaler/soekMalUtils'
import { getDollySoekInitialValues } from '@/pages/dollySoek/dollySoekInitialValues'

const fjernFalseVerdier = (verdi: any): any => {
	if (Array.isArray(verdi)) {
		return verdi.map(fjernFalseVerdier)
	}
	if (_.isPlainObject(verdi)) {
		return Object.fromEntries(
			Object.entries(verdi)
				.filter(([, value]) => value !== false)
				.map(([key, value]) => [key, fjernFalseVerdier(value)]),
		)
	}
	return verdi
}

export const tilDollySoekMal = (verdier: Record<string, unknown>): Record<string, unknown> => {
	const { side, antall, seed, ...kriterier } = _.cloneDeep(verdier ?? {})
	_.unset(kriterier, 'personRequest.ident')
	_.unset(kriterier, 'personRequest.harSkjerming')
	return fjernTommeVerdier(fjernFalseVerdier(kriterier)) ?? {}
}

export const fraDollySoekMal = (soekKriterier: Record<string, unknown>, antall: number) =>
	_.merge(getDollySoekInitialValues(), _.cloneDeep(tilDollySoekMal(soekKriterier)), {
		antall,
		side: 0,
		seed: null,
	})
