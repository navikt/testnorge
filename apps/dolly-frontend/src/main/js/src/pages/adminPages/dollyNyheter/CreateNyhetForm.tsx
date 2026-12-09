import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Button, HStack, InlineMessage, Textarea, TextField, VStack } from '@navikt/ds-react'
import { CreateNyhetInput, useDollyNyheter } from '@/utils/hooks/useDollyNyheter'

const TITTEL_MAKS_LENGDE = 100
const BESKRIVELSE_MAKS_LENGDE = 300
const MELDING_MAKS_LENGDE = 2000

const tommeVerdier: CreateNyhetInput = {
	tittel: '',
	beskrivelse: '',
	melding: '',
}

export const CreateNyhetForm = () => {
	const { createNyhet } = useDollyNyheter()
	const [serverError, setServerError] = useState<string | null>(null)
	const [success, setSuccess] = useState(false)

	const { handleSubmit, reset, control, formState } = useForm<CreateNyhetInput>({
		defaultValues: tommeVerdier,
	})

	const nullstillMeldinger = () => {
		setServerError(null)
		setSuccess(false)
	}

	const onSubmit = async (data: CreateNyhetInput) => {
		nullstillMeldinger()
		try {
			await createNyhet(data)
			setSuccess(true)
			reset(tommeVerdier)
		} catch (e: any) {
			setServerError(e.message || 'Ukjent feil')
		}
	}

	return (
		<form onSubmit={handleSubmit(onSubmit)}>
			<h2>Opprett ny nyhet</h2>
			<VStack gap="space-16">
				<Controller
					name="tittel"
					control={control}
					rules={{
						required: 'Påkrevd',
						maxLength: { value: TITTEL_MAKS_LENGDE, message: `Maks ${TITTEL_MAKS_LENGDE} tegn` },
					}}
					render={({ field, fieldState }) => (
						<TextField
							{...field}
							label="Tittel"
							maxLength={TITTEL_MAKS_LENGDE}
							error={fieldState.error?.message}
						/>
					)}
				/>

				<Controller
					name="beskrivelse"
					control={control}
					rules={{
						required: 'Påkrevd',
						maxLength: {
							value: BESKRIVELSE_MAKS_LENGDE,
							message: `Maks ${BESKRIVELSE_MAKS_LENGDE} tegn`,
						},
					}}
					render={({ field, fieldState }) => (
						<Textarea
							{...field}
							label="Beskrivelse"
							description="Kort tekst som vises før nyheten åpnes."
							maxLength={BESKRIVELSE_MAKS_LENGDE}
							error={fieldState.error?.message}
						/>
					)}
				/>

				<Controller
					name="melding"
					control={control}
					rules={{
						required: 'Påkrevd',
						maxLength: { value: MELDING_MAKS_LENGDE, message: `Maks ${MELDING_MAKS_LENGDE} tegn` },
					}}
					render={({ field, fieldState }) => (
						<Textarea
							{...field}
							label="Melding"
							description="Hele teksten som vises når nyheten åpnes."
							maxLength={MELDING_MAKS_LENGDE}
							minRows={5}
							error={fieldState.error?.message}
						/>
					)}
				/>

				<HStack gap="space-12" align="center" marginBlock="space-8 space-0">
					<Button type="submit" loading={formState.isSubmitting}>
						Opprett
					</Button>
					<Button
						type="button"
						variant="secondary"
						disabled={formState.isSubmitting}
						onClick={() => {
							reset(tommeVerdier)
							nullstillMeldinger()
						}}
					>
						Nullstill
					</Button>
					{serverError && (
						<InlineMessage status="error">
							{`Klarte ikke å opprette nyhet: ${serverError.replace(/\?\S*/, '')}`}
						</InlineMessage>
					)}
					{success && <InlineMessage status="success">Nyhet opprettet</InlineMessage>}
				</HStack>
			</VStack>
		</form>
	)
}
