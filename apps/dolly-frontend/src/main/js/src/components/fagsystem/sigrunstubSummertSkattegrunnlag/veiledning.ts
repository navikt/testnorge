import { erStoettetSpesifiseringType } from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/spesifiseringTyper'

export type Oppgjoerstype = 'fastland' | 'svalbard' | 'kildeskattPaaLoenn'

export type VeiledningRegel = {
	tekniskNavn: string
	kategori: string
	oppgjoerstype: Array<Oppgjoerstype>
	spesifikasjonstype: Array<string>
	fradato: string
	tildato: string
}

export const grunnlagListerMedOppgjoerstype: Array<{ navn: string; oppgjoerstype: Oppgjoerstype }> =
	[
		{ navn: 'grunnlag', oppgjoerstype: 'fastland' },
		{ navn: 'kildeskattPaaLoennGrunnlag', oppgjoerstype: 'kildeskattPaaLoenn' },
		{ navn: 'svalbardGrunnlag', oppgjoerstype: 'svalbard' },
	]

const getAar = (dato: string) => parseInt(dato.substring(0, 4))

const erGyldigForInntektsaar = (regel: VeiledningRegel, inntektsaar?: number | string | null) => {
	if (!inntektsaar) {
		return true
	}
	const aar = parseInt(String(inntektsaar))
	return getAar(regel.fradato) <= aar && aar <= getAar(regel.tildato)
}

export const getGyldigeRegler = (
	regler: Array<VeiledningRegel>,
	oppgjoerstype: Oppgjoerstype,
	inntektsaar?: number | string | null,
) =>
	regler.filter(
		(regel) =>
			regel.oppgjoerstype.includes(oppgjoerstype) && erGyldigForInntektsaar(regel, inntektsaar),
	)

export const getStoettedeSpesifikasjonstyper = (regel?: VeiledningRegel | null) =>
	regel?.spesifikasjonstype?.filter(erStoettetSpesifiseringType) ?? []
