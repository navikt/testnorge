import useSWR from 'swr'
import { fetcher } from '@/api'
import { Mal, OversiktResponse } from '@/utils/hooks/useMaler'
import { SoekMalType, templateSearchMalerUrl } from '@/components/ui/soekMaler/soekMalTyper'

export const useSoekMalerOversikt = (soekType: SoekMalType) => {
	const { data, isLoading, error, mutate } = useSWR<OversiktResponse, Error>(
		`${templateSearchMalerUrl(soekType)}/oversikt`,
		fetcher,
	)
	return {
		brukere: data?.brukereMedMaler,
		loading: isLoading,
		error: error,
		mutate: mutate,
	}
}

export const useSoekMalerBruker = (soekType: SoekMalType, brukerId?: string) => {
	const { data, isLoading, error, mutate } = useSWR<Mal[], Error>(
		brukerId ? `${templateSearchMalerUrl(soekType)}/brukerId/${brukerId}` : null,
		fetcher,
	)

	return {
		maler: data,
		loading: isLoading,
		error: error,
		mutate: mutate,
	}
}
