export const PersoniformasjonPaths = [
	'personRequest.kjoenn',
	'personRequest.statsborgerskap',
	'personRequest.personStatus',
	'personRequest.alderFom',
	'personRequest.alderTom',
	'personRequest.erLevende',
	'personRequest.erDoed',
	'personRequest.harVerge',
	'personRequest.harInnflytting',
	'personRequest.harUtflytting',
	'personRequest.harSikkerhetstiltak',
	'personRequest.harTilrettelagtKommunikasjon',
	'personRequest.harSkjerming',
	'personRequest.antallStatsborgerskap',
]

export const AdresserPaths = [
	'personRequest.adresse.kommunenummer',
	'personRequest.adresse.postnummer',
	'personRequest.adresse.bydelsnummer',
	'personRequest.adresse.addressebeskyttelse',
	'personRequest.adresse.harBydelsnummer',
	'personRequest.adresse.harBostedsadresse',
	'personRequest.adresse.harUtenlandsadresse',
	'personRequest.adresse.harMatrikkeladresse',
	'personRequest.adresse.harUkjentAdresse',
	'personRequest.adresse.harKontaktadresse',
	'personRequest.adresse.harOppholdsadresse',
	'personRequest.adresse.adressehistorikk.antallBostedsadresser',
	'personRequest.adresse.adressehistorikk.antallKontaktadresser',
	'personRequest.adresse.adressehistorikk.antallOppholdsadresser',
]

export const FamilierelasjonerPaths = [
	'personRequest.sivilstand',
	'personRequest.harBarn',
	'personRequest.harForeldre',
	'personRequest.harDoedfoedtBarn',
	'personRequest.harForeldreAnsvar',
	'personRequest.adresse.harDeltBosted',
	'personRequest.antallRelasjoner',
]

export const IdentifikasjonPaths = [
	'personRequest.ident',
	'personRequest.identtype',
	'personRequest.harFalskIdentitet',
	'personRequest.harUtenlandskIdentifikasjonsnummer',
	'personRequest.harNyIdentitet',
]

export const AnnetPaths = [
	'personRequest.harOpphold',
	'personRequest.harKontaktinformasjonForDoedsbo',
]

export const FagsystemerPaths = ['registreRequest', 'miljoer', 'kilde']

export const dollySoekMalPathGroups = {
	fagsystemer: FagsystemerPaths,
	personinformasjon: PersoniformasjonPaths,
	adresser: AdresserPaths,
	familierelasjoner: FamilierelasjonerPaths,
	identifikasjon: IdentifikasjonPaths,
	annet: AnnetPaths,
}

export const dollySoekMalLabel = (path: string) => path.split('.').pop() ?? path
