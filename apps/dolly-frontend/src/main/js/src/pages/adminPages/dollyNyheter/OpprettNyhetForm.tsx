import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { Button, HStack, InlineMessage, Textarea, TextField, VStack } from '@navikt/ds-react'
import { OpprettNyhetInput, useDollyNyheter } from '@/utils/hooks/useDollyNyheter'

const TITTEL_MAKS_LENGDE = 50
const BESKRIVELSE_MAKS_LENGDE = 100
const MELDING_MAKS_LENGDE = 2000

const initialValues: OpprettNyhetInput = {
	title: '',
	beskrivelse: '',
	message: '',
}

export const OpprettNyhetForm = () => {
	const { opprettNyhet } = useDollyNyheter()
	const [serverError, setServerError] = useState<string | null>(null)
	const [success, setSuccess] = useState(false)

	const { handleSubmit, reset, control, formState } = useForm<OpprettNyhetInput>({
		defaultValues: initialValues,
	})

	const nullstillMeldinger = () => {
		setServerError(null)
		setSuccess(false)
	}

	const onSubmit = async (data: OpprettNyhetInput) => {
		nullstillMeldinger()
		try {
			await opprettNyhet(data)
			setSuccess(true)
			reset(initialValues)
		} catch (e: any) {
			setServerError(e.message || 'Ukjent feil')
		}
	}

	return (
		<form onSubmit={handleSubmit(onSubmit)}>
			<h2>Opprett nyhet</h2>
			<VStack gap="space-16">
				<Controller
					name="title"
					control={control}
					rules={{
						required: 'Feltet er påkrevd',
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
						required: 'Feltet er påkrevd',
						maxLength: {
							value: BESKRIVELSE_MAKS_LENGDE,
							message: `Maks ${BESKRIVELSE_MAKS_LENGDE} tegn`,
						},
					}}
					render={({ field, fieldState }) => (
						<TextField
							{...field}
							label="Beskrivelse"
							description="Kort tekst som vises før nyheten åpnes."
							maxLength={BESKRIVELSE_MAKS_LENGDE}
							error={fieldState.error?.message}
						/>
					)}
				/>
				<Controller
					name="message"
					control={control}
					rules={{
						required: 'Feltet er påkrevd',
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
							reset(initialValues)
							nullstillMeldinger()
						}}
					>
						Nullstill
					</Button>
					{serverError && (
						<InlineMessage status="error">
							{`Oppretting av nyhet feilet: ${serverError.replace(/\?\S*/, '')}`}
						</InlineMessage>
					)}
					{success && <InlineMessage status="success">Nyhet opprettet</InlineMessage>}
				</HStack>
			</VStack>
		</form>
	)
}
