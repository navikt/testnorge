export const getHilsen = (tidspunkt: Date) => {
	const time = tidspunkt.getHours()
	if (time < 5) return 'God natt'
	if (time < 10) return 'God morgen'
	if (time < 12) return 'God formiddag'
	if (time < 18) return 'God ettermiddag'
	return 'God kveld'
}

export const getFornavn = (brukernavn?: string) => {
	if (!brukernavn) return ''
	const [etternavnEllerFulltNavn, fornavn] = brukernavn.split(',')
	const navn = (fornavn ?? etternavnEllerFulltNavn).trim()
	return navn.split(/\s+/)[0] ?? ''
}
