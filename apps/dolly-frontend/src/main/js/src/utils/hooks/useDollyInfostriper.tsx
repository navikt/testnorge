import { useCallback } from 'react'
import useSWR, { mutate as globalMutate } from 'swr'
import { BACKGROUND_REQUEST_HEADERS } from '@/components/utlogging/sessionExpired'
import { csrfFetch } from '@/api/csrf'

export interface InfoStripeType {
	id: number
	title?: string | null
	message: string
	type: 'INFO' | 'WARNING' | 'ERROR' | 'SUCCESS'
	start: Date
	expires: Date
}

export interface CreateInfostripeInput {
	type: InfoStripeType['type']
	title?: string | null
	message: string
	start: Date | string | null
	expires: Date | string | null
}

export interface UpdateInfostripeInput extends CreateInfostripeInput {
	id: number
}

const INFOSTRIPE_URL = '/testnav-varslinger-service/api/v1/infostripe'
const FUTURE_KEY = `${INFOSTRIPE_URL}?inkluderFremtidige=true`

export const useDollyInfostriper = (inkluderFremtidige = false) => {
	const listUrl = inkluderFremtidige ? FUTURE_KEY : INFOSTRIPE_URL

	const { data, isLoading, error, mutate } = useSWR<InfoStripeType[], Error>(
		listUrl,
		async (url: string) => {
			const resp = await fetch(url, { headers: BACKGROUND_REQUEST_HEADERS })
			if (!resp.ok) throw new Error(`Failed ${resp.status}`)
			return resp.json()
		},
		{ refreshInterval: 60000, dedupingInterval: 60000 },
	)

	const revalidateAll = useCallback(async () => {
		await Promise.all([globalMutate(INFOSTRIPE_URL), globalMutate(FUTURE_KEY)])
	}, [])

	const createInfostripe = useCallback(
		async (input: CreateInfostripeInput) => {
			const resp = await csrfFetch(INFOSTRIPE_URL, {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify(input),
			})
			if (!resp.ok) throw new Error(`Create failed ${resp.status}`)
			await revalidateAll()
		},
		[revalidateAll],
	)

	const updateInfostripe = useCallback(
		async (input: UpdateInfostripeInput) => {
			const url = `${INFOSTRIPE_URL}/${input.id}`
			const resp = await csrfFetch(url, {
				method: 'PUT',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify(input),
			})
			if (!resp.ok) throw new Error(`Update failed ${resp.status}`)
			await revalidateAll()
		},
		[revalidateAll],
	)

	const deleteInfostripe = useCallback(
		async (id: number) => {
			const url = `${INFOSTRIPE_URL}/${id}`
			const previous = data
			await mutate((curr) => (curr ? curr.filter((c) => c.id !== id) : curr), { revalidate: false })
			const resp = await csrfFetch(url, { method: 'DELETE' })
			if (!resp.ok) {
				await mutate(previous, { revalidate: false })
				throw new Error(`Delete failed ${resp.status}`)
			}
			await revalidateAll()
		},
		[data, mutate, revalidateAll],
	)

	return {
		infostriper: Array.isArray(data) ? data : [],
		loading: isLoading,
		error,
		createInfostripe,
		updateInfostripe,
		deleteInfostripe,
	}
}
