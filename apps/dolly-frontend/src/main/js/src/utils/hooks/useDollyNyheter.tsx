import { useCallback } from 'react'
import useSWR from 'swr'
import { fetcher } from '@/api'
import { csrfFetch } from '@/api/csrf'

export interface CreateNyhetInput {
	title: string
	beskrivelse: string
	message: string
}

export interface Nyhet extends CreateNyhetInput {
	id: number
}

const NYHET_URL = '/testnav-varslinger-service/api/v1/nyhet'

export const useSisteNyhet = () => {
	const { data, isLoading, error } = useSWR<Nyhet, Error>(`${NYHET_URL}/siste`, fetcher, {
		shouldRetryOnError: false,
	})

	return { nyhet: data, loading: isLoading, error }
}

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
