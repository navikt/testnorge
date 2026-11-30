import { describe, expect, it } from 'vitest'
import { getFornavn, getHilsen } from '@/pages/hjem/hilsen'

const klokka = (time: number, minutt = 0) => new Date(2026, 10, 27, time, minutt)

describe('getHilsen', () => {
	it.each([
		[0, 'God natt'],
		[4, 'God natt'],
		[5, 'God morgen'],
		[9, 'God morgen'],
		[10, 'God formiddag'],
		[11, 'God formiddag'],
		[12, 'God ettermiddag'],
		[17, 'God ettermiddag'],
		[18, 'God kveld'],
		[23, 'God kveld'],
	])('gir riktig hilsen klokka %i', (time, forventet) => {
		expect(getHilsen(klokka(time, 59))).toBe(forventet)
	})
})

describe('getFornavn', () => {
	it('henter første fornavn fra "Etternavn, Fornavn Mellomnavn"', () => {
		expect(getFornavn('Nordmann, Ola Kristian')).toBe('Ola')
	})

	it('henter første ord når navnet mangler komma', () => {
		expect(getFornavn('Kari Nordmann')).toBe('Kari')
	})

	it('gir tom streng når brukernavn mangler', () => {
		expect(getFornavn(undefined)).toBe('')
	})
})
