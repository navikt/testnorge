import { useCallback } from 'react'
import { csrfFetch } from '@/api/csrf'

export interface CreateNyhetInput {
	tittel: string
	beskrivelse: string
	melding: string
}

const NYHET_URL = '/dolly-backend/api/v1/nyhet'

export const useDollyNyheter = () => {
	const createNyhet = useCallback(async (input: CreateNyhetInput) => {
		const resp = await csrfFetch(NYHET_URL, {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify(input),
		})
		if (!resp.ok) throw new Error(`Create failed ${resp.status}`)
	}, [])

	return { createNyhet }
}
