import { useSWRConfig } from 'swr'

export const REGEX_BACKEND_GRUPPER = /^\/dolly-backend\/api\/v1\/gruppe/
export const REGEX_BACKEND_BRUKER = /^\/dolly-backend\/api\/v1\/bruker\/current/
export const REGEX_BACKEND_BESTILLINGER = /^\/dolly-backend\/api\/v1\/bestilling/
export const REGEX_BACKEND_ORGANISASJONER = /^\/dolly-backend\/api\/v1\/organisasjon/
export const REGEX_BACKEND_TRANSAKSJONID = /^\/dolly-backend\/api\/v1\/transaksjonid/
export const REGEX_TESTNAV = /\/testnav-/
export const REGEX_TEMPLATE_SEARCH_MALER =
	/^\/testnav-template-search-service\/api\/v1\/(tenor|dolly)\/maler\/personer/

export const useMatchMutate = () => {
	const { cache, mutate } = useSWRConfig()

	return (matcher: RegExp, ...args: unknown[]) => {
		if (!(cache instanceof Map)) {
			throw new Error('Expected SWR cache to be a Map')
		}

		const keysToMutate: string[] = []
		for (const key of cache.keys()) {
			if (matcher.test(String(key))) {
				keysToMutate.push(key)
			}
		}

		if (keysToMutate.length === 0) {
			return Promise.resolve([])
		}

		const fetchPromises = keysToMutate.map((key) => mutate(key, ...args).catch(() => undefined))

		return Promise.all(fetchPromises)
	}
}
