import api from '@/api'
import Request from '@/service/services/Request'
import { SoekMalType, templateSearchMalerUrl } from '@/components/ui/soekMaler/soekMalTyper'

export type SoekMalFeil = Error & { status?: number }

const sendSoekMal = (url: string, method: 'POST' | 'PATCH', body: object) =>
	api.fetchJson(url, { method, retry: false }, body).then((data: any) => {
		if (data?.status >= 400) {
			throw Object.assign(new Error(data.message), { status: data.status })
		}
		return data
	})

export const soekMalFeilmelding = (error: SoekMalFeil) => {
	if (error?.status === 409) {
		return 'Du har allerede en mal med dette navnet.'
	}
	if (error?.status === 400 && error.message) {
		return error.message
	}
	return 'Malen kunne ikke lagres. Prøv igjen senere.'
}

export const opprettSoekMal = (soekType: SoekMalType, verdier: any, malNavn: string) => {
	if (!malNavn) {
		return null
	}
	return sendSoekMal(templateSearchMalerUrl(soekType), 'POST', {
		malNavn: malNavn,
		soekKriterier: verdier,
	})
}

export const slettSoekMal = async (soekType: SoekMalType, id: number) => {
	try {
		const response = await Request.delete(`${templateSearchMalerUrl(soekType)}/${id}`)
		if (!response.ok) {
			throw new Error(response.statusText)
		}
		return response
	} catch (error) {
		console.error(error)
		throw error
	}
}

export const endreSoekMal = (soekType: SoekMalType, id: number, malNavn: string) =>
	sendSoekMal(`${templateSearchMalerUrl(soekType)}/${id}`, 'PATCH', { malNavn: malNavn })
