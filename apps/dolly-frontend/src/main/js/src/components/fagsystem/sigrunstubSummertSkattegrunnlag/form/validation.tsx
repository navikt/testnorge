import { ifPresent, messages, requiredNumber, requiredString } from '@/utils/YupValidations'
import * as Yup from 'yup'
import {
	getSpesifiseringFelter,
	SpesifiseringFelt,
} from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/spesifiseringTyper'

const nullableNumber = () =>
	Yup.number()
		.transform((i, j) => (j === '' ? null : i))
		.nullable()

const kjoeretoeyValidation = {
	aarForFoerstegangsregistrering: nullableNumber()
		.positive(messages.positive)
		.min(1900, 'Valgt år må være etter 1900')
		.max(new Date().getFullYear(), 'Valgt år må være senest i år'),
	beloep: nullableNumber().positive(messages.positive),
	eierandel: nullableNumber().positive(messages.positive),
	formuesverdi: nullableNumber().integer().positive(messages.positive),
	formuesverdiForFormuesandel: nullableNumber().integer().positive(messages.positive),
}

const getFeltValidation = (felt: SpesifiseringFelt) => {
	switch (felt.type) {
		case 'heltall':
			return nullableNumber().integer()
		case 'desimal':
			return nullableNumber()
		case 'boolean':
			return Yup.boolean().nullable()
		default:
			return Yup.string().nullable()
	}
}

const spesifiseringValidation = Yup.lazy((spesifisering) => {
	const feltValidation = Object.fromEntries(
		getSpesifiseringFelter(spesifisering?.type).map((felt) => [felt.navn, getFeltValidation(felt)]),
	)
	return Yup.object({
		type: requiredString,
		...feltValidation,
		...(spesifisering?.type === 'Kjoeretoey' ? kjoeretoeyValidation : {}),
	})
})

const grunnlagValidation = Yup.object({
	tekniskNavn: requiredString,
	kategori: Yup.string().nullable(),
	andelOverfoertFraBarn: nullableNumber().integer().positive(messages.positive),
	beloep: requiredNumber.positive(messages.positive).transform((i, j) => (j === '' ? null : i)),
	spesifisering: Yup.array().of(spesifiseringValidation),
})

export const validation = {
	sigrunstubSummertSkattegrunnlag: ifPresent(
		'$sigrunstubSummertSkattegrunnlag',
		Yup.array().of(
			Yup.object({
				inntektsaar: requiredString,
				stadie: requiredString,
				ajourholdstidspunkt: Yup.date().nullable(),
				skatteoppgjoersdato: Yup.date().nullable(),
				skjermet: Yup.boolean().nullable(),
				grunnlag: Yup.array().of(grunnlagValidation).nullable(),
				kildeskattPaaLoennGrunnlag: Yup.array().of(grunnlagValidation).nullable(),
				svalbardGrunnlag: Yup.array().of(grunnlagValidation).nullable(),
			}),
		),
	),
}
