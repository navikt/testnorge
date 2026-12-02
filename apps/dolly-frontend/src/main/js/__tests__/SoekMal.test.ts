import { describe, expect, it } from 'vitest'
import { fjernTommeVerdier } from '@/components/ui/soekMaler/soekMalUtils'
import { fraDollySoekMal, tilDollySoekMal } from '@/pages/dollySoek/dollySoekMal'
import { getDollySoekInitialValues } from '@/pages/dollySoek/dollySoekInitialValues'

describe('fjernTommeVerdier', () => {
	it('should remove empty values and empty nested objects', () => {
		const request = {
			kjoenn: 'MANN',
			tom: '',
			ingen: null,
			navn: { harMellomnavn: undefined },
			relasjoner: { relasjon: ['FAR', null, 'MOR'] },
		}

		expect(fjernTommeVerdier(request)).toEqual({
			kjoenn: 'MANN',
			relasjoner: { relasjon: ['FAR', 'MOR'] },
		})
	})

	it('should keep false and dates', () => {
		const dato = new Date(2020, 0, 1)

		expect(fjernTommeVerdier({ harFalskIdentitet: false, foedselsdato: dato })).toEqual({
			harFalskIdentitet: false,
			foedselsdato: dato,
		})
	})
})

describe('tilDollySoekMal', () => {
	it('should keep only selected search criteria', () => {
		const verdier = getDollySoekInitialValues()
		verdier.registreRequest = ['AAREG']
		verdier.personRequest.kjoenn = 'KVINNE'
		verdier.personRequest.harBarn = true
		verdier.personRequest.adresse.kommunenummer = '0301'

		expect(tilDollySoekMal(verdier)).toEqual({
			registreRequest: ['AAREG'],
			personRequest: {
				kjoenn: 'KVINNE',
				harBarn: true,
				adresse: { kommunenummer: '0301' },
			},
		})
	})

	it('should remove ident, paging and UI-only fields', () => {
		const verdier = {
			...getDollySoekInitialValues(),
			side: 3,
			antall: 50,
			seed: 1234,
			registreRequest: ['SKJERMING'],
		}
		verdier.personRequest.ident = '12345'
		verdier.personRequest.harSkjerming = true

		expect(tilDollySoekMal(verdier)).toEqual({ registreRequest: ['SKJERMING'] })
	})

	it('should return an empty object when no criteria are selected', () => {
		expect(tilDollySoekMal(getDollySoekInitialValues())).toEqual({})
	})

	it('should not modify the form values', () => {
		const verdier = getDollySoekInitialValues()
		verdier.personRequest.kjoenn = 'MANN'
		const kopi = structuredClone(verdier)

		tilDollySoekMal(verdier)

		expect(verdier).toEqual(kopi)
	})
})

describe('fraDollySoekMal', () => {
	it('should replace criteria with the template and keep page size', () => {
		const request = fraDollySoekMal(
			{
				registreRequest: ['INST2'],
				personRequest: { harVerge: true, adresse: { postnummer: '0150' } },
			},
			50,
		)

		expect(request.antall).toBe(50)
		expect(request.side).toBe(0)
		expect(request.seed).toBeNull()
		expect(request.registreRequest).toEqual(['INST2'])
		expect(request.personRequest.harVerge).toBe(true)
		expect(request.personRequest.harBarn).toBe(false)
		expect(request.personRequest.adresse.postnummer).toBe('0150')
		expect(request.personRequest.adresse.kommunenummer).toBeNull()
	})

	it('should ignore ident and paging stored in the template', () => {
		const request = fraDollySoekMal(
			{ side: 5, antall: 100, seed: 99, personRequest: { ident: '12345', kjoenn: 'MANN' } },
			10,
		)

		expect(request.antall).toBe(10)
		expect(request.side).toBe(0)
		expect(request.seed).toBeNull()
		expect(request.personRequest.ident).toBeNull()
		expect(request.personRequest.kjoenn).toBe('MANN')
	})
})
