import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useForm } from 'react-hook-form'
import { yupResolver } from '@hookform/resolvers/yup'
import { Button, Dialog, ErrorMessage, TextField, VStack } from '@navikt/ds-react'
import { DollyApi } from '@/service/Api'
import { gruppeValidation } from '@/components/redigerGruppe/RedigerGruppe'

interface OpprettGruppeDialogProps {
	onClose: () => void
}

const FORM_ID = 'opprett-gruppe-hjem'

export const OpprettGruppeDialog = ({ onClose }: OpprettGruppeDialogProps) => {
	const navigate = useNavigate()
	const [isLoading, setIsLoading] = useState(false)
	const [feilmelding, setFeilmelding] = useState('')

	const {
		register,
		handleSubmit,
		formState: { errors },
	} = useForm({
		mode: 'onChange',
		defaultValues: { navn: '', hensikt: '' },
		resolver: yupResolver(gruppeValidation),
	})

	const handleOpprettGruppe = (values: { navn: string; hensikt: string }) => {
		setIsLoading(true)
		setFeilmelding('')
		DollyApi.createGruppe(values)
			.then((response: any) => {
				const gruppeId = response?.data?.id
				if (response?.error || !gruppeId) {
					setFeilmelding('Noe gikk galt under oppretting av gruppe: ' + (response?.error ?? ''))
					setIsLoading(false)
					return
				}
				void navigate(`/gruppe/${gruppeId}`)
			})
			.catch((error: Error) => {
				setFeilmelding('Noe gikk galt under oppretting av gruppe: ' + error.message)
				setIsLoading(false)
			})
	}

	return (
		<Dialog open onOpenChange={(open) => !open && onClose()}>
			<Dialog.Popup closeOnOutsideClick={false}>
				<Dialog.Header>
					<Dialog.Title>Opprett ny gruppe</Dialog.Title>
					<Dialog.Description>
						Gi gruppen et navn og beskriv hva du skal bruke den til.
					</Dialog.Description>
				</Dialog.Header>
				<Dialog.Body>
					<form id={FORM_ID} onSubmit={handleSubmit(handleOpprettGruppe)}>
						<VStack gap="space-16">
							<TextField {...register('navn')} label="Navn" error={errors.navn?.message} />
							<TextField {...register('hensikt')} label="Hensikt" error={errors.hensikt?.message} />
							{feilmelding && <ErrorMessage showIcon>{feilmelding}</ErrorMessage>}
						</VStack>
					</form>
				</Dialog.Body>
				<Dialog.Footer>
					<Dialog.CloseTrigger>
						<Button variant="secondary">Avbryt</Button>
					</Dialog.CloseTrigger>
					<Button type="submit" form={FORM_ID} variant="primary" loading={isLoading}>
						Opprett og gå til gruppe
					</Button>
				</Dialog.Footer>
			</Dialog.Popup>
		</Dialog>
	)
}
