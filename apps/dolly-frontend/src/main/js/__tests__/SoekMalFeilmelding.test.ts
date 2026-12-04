import { describe, expect, it } from 'vitest'
import { soekMalFeilmelding } from '@/service/services/templatesearch/TemplateSearch'

const feil = (status?: number, message = '') => Object.assign(new Error(message), { status })

describe('soekMalFeilmelding', () => {
	it('should explain a duplicate name on conflict', () => {
		expect(soekMalFeilmelding(feil(409))).toBe('Du har allerede en mal med dette navnet.')
	})

	it('should show the validation message from the backend on bad request', () => {
		expect(soekMalFeilmelding(feil(400, 'Malnavn må oppgis.'))).toBe('Malnavn må oppgis.')
	})

	it('should fall back to a generic message for other errors', () => {
		expect(soekMalFeilmelding(feil(503, 'Service Unavailable'))).toBe(
			'Malen kunne ikke lagres. Prøv igjen senere.',
		)
	})
})
