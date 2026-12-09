const month = new Date().getMonth() // Ulik de andre, Januar=0, Februar=1...
const day = new Date().getDate()
const weekDay = new Date().getDay()

export const isHalloween = (month === 9 && day > 14) || (month === 10 && day === 0)
export const isSpring = month >= 2 && month <= 4
export const isSummer = month >= 5 && month <= 7
export const isFall = month >= 8 && month <= 10
export const isWinter = month === 0 || month === 1
export const isChristmas = month === 11
export const isEaster = (month === 2 && day >= 30) || (month === 3 && day <= 6)
export const isFaarikaal = month === 8 && day > 23 && weekDay === 4

export type Sesong =
	'paaske' | 'vaar' | 'sommer' | 'halloween' | 'faarikaal' | 'hoest' | 'vinter' | 'jul' | 'standard'

export const getSesong = (): Sesong => {
	if (isEaster) return 'paaske'
	if (isSpring) return 'vaar'
	if (isSummer) return 'sommer'
	if (isHalloween) return 'halloween'
	if (isFaarikaal) return 'faarikaal'
	if (isFall) return 'hoest'
	if (isWinter) return 'vinter'
	if (isChristmas) return 'jul'
	return 'standard'
}

export const getSesongBakgrunnsfarge = (): string => {
	if (isHalloween) return '#c0b2d2'
	if (isWinter) return '#0C6B99'
	if (isChristmas) return '#005077'
	return '#cce4ee'
}

export const harMoerkBakgrunn = (): boolean => isWinter || isChristmas
