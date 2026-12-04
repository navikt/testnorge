export type SoekMalType = 'tenor' | 'dolly'

export const SoekMalTyper = {
	TENOR: 'tenor',
	DOLLY: 'dolly',
} as const satisfies Record<string, SoekMalType>

export const templateSearchMalerUrl = (soekType: SoekMalType) =>
	`/testnav-template-search-service/api/v1/${soekType}/maler/personer`
