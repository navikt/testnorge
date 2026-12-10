import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { sivilstand } from '@/components/fagsystem/pdlf/form/validation/partials/familierelasjoner'

beforeEach(() => {
	vi.useFakeTimers({ toFake: ['Date'] })
	vi.setSystemTime(new Date(2026, 11, 8, 5))
})

afterEach(() => {
	vi.useRealTimers()
})

describe.each(['GIFT', 'SAMBOER'])('validering av sivilstandsdato for %s', (type) => {
	it.each(['2026-12-07T06:00:00', '2026-12-08T06:00:00', '08.12.2026'])(
		'godtar %s når datoen er i dag eller tidligere',
		async (sivilstandsdato) => {
			await expect(sivilstand.validate({ type, sivilstandsdato })).resolves.toBeDefined()
		},
	)

	it.each([
		{ format: 'datovelgerens ISO-streng', sivilstandsdato: '2026-12-09T06:00:00' },
		{ format: 'DD.MM.ÅÅÅÅ', sivilstandsdato: '09.12.2026' },
		{ format: 'Date-objekt', sivilstandsdato: new Date(2026, 11, 9, 6) },
	])('avviser fremtidig dato som $format', async ({ sivilstandsdato }) => {
		await expect(sivilstand.validate({ type, sivilstandsdato })).rejects.toMatchObject({
			path: 'sivilstandsdato',
			message: 'Dato kan ikke være i fremtiden',
		})
	})
})

describe('påkrevd dato for sivilstand', () => {
	it.each([undefined, null, ''])('krever sivilstandsdato for samboer ved %s', async (dato) => {
		await expect(
			sivilstand.validate({ type: 'SAMBOER', sivilstandsdato: dato }),
		).rejects.toMatchObject({ path: 'sivilstandsdato', message: 'Feltet er påkrevd' })
	})

	it('avviser ugyldig datoformat for samboer', async () => {
		await expect(
			sivilstand.validate({ type: 'SAMBOER', sivilstandsdato: 'ikke en dato' }),
		).rejects.toMatchObject({ path: 'sivilstandsdato', message: 'Ugyldig dato-format' })
	})

	it('krever en av datoene når PDL er master', async () => {
		await expect(
			sivilstand.validate({ type: 'GIFT', master: 'PDL' }, { abortEarly: false }),
		).rejects.toMatchObject({
			inner: expect.arrayContaining([
				expect.objectContaining({ path: 'sivilstandsdato' }),
				expect.objectContaining({ path: 'bekreftelsesdato' }),
			]),
		})
	})

	it('godtar bekreftelsesdato i stedet for sivilstandsdato når PDL er master', async () => {
		await expect(
			sivilstand.validate({ type: 'GIFT', master: 'PDL', bekreftelsesdato: '2026-12-08T06:00:00' }),
		).resolves.toBeDefined()
	})

	it('avviser fremtidig bekreftelsesdato når PDL er master', async () => {
		await expect(
			sivilstand.validate({ type: 'GIFT', master: 'PDL', bekreftelsesdato: '2026-12-09T06:00:00' }),
		).rejects.toMatchObject({
			path: 'bekreftelsesdato',
			message: 'Dato kan ikke være i fremtiden',
		})
	})
})
