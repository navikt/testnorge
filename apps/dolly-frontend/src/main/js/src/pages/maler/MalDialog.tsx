import React, { useEffect, useRef, useState } from 'react'
import { DollyApi } from '@/service/Api'
import {
	REGEX_BACKEND_BESTILLINGER,
	REGEX_BACKEND_GRUPPER,
	REGEX_BACKEND_ORGANISASJONER,
	REGEX_TEMPLATE_SEARCH_MALER,
	useMatchMutate,
} from '@/utils/hooks/useMutate'
import { FormProvider, useForm } from 'react-hook-form'
import { Button, Dialog, TextField } from '@navikt/ds-react'
import {
	opprettSoekMal,
	SoekMalFeil,
	soekMalFeilmelding,
} from '@/service/services/templatesearch/TemplateSearch'
import { SoekMalType, SoekMalTyper } from '@/components/ui/soekMaler/soekMalTyper'

export const malTyper = {
	ORGANISASJON: 'ORGANISASJON',
	BESTILLING: 'BESTILLING',
	PERSON: 'PERSON',
	DOLLYSOEK: 'DOLLYSOEK',
	TENORSOEK: 'TENORSOEK',
}

const soekMalTypeForMalType: Record<string, SoekMalType> = {
	[malTyper.TENORSOEK]: SoekMalTyper.TENOR,
	[malTyper.DOLLYSOEK]: SoekMalTyper.DOLLY,
}

type MalDialogProps = {
	id?: string
	verdier?: any
	malType: string
	open: boolean
	setOpen: (open: boolean) => void
}

export const MalDialog = ({ id, verdier, malType, open, setOpen }: MalDialogProps) => {
	const [isLoading, setIsLoading] = useState(false)
	const [nyttMalnavn, setMalnavn] = useState('')
	const [feilmelding, setFeilmelding] = useState<string | null>(null)
	const matchMutate = useMatchMutate()
	const formMethods = useForm()

	const inputRef = useRef<HTMLInputElement>(null)
	const erSoekMal = malType in soekMalTypeForMalType
	const aapningRef = useRef(0)

	useEffect(() => {
		if (open) {
			aapningRef.current += 1
			setMalnavn('')
			setFeilmelding(null)
			setIsLoading(false)
		}
	}, [open])

	const lagreMal = () => {
		setIsLoading(true)
		switch (malType) {
			case malTyper.ORGANISASJON:
				DollyApi.lagreOrganisasjonMalFraBestillingId(id, nyttMalnavn)
					.then(() => matchMutate(REGEX_BACKEND_ORGANISASJONER))
					.then(setIsLoading(false))
					.then(setOpen(false))
				break
			case malTyper.BESTILLING:
				DollyApi.lagreMalFraBestillingId(id, nyttMalnavn)
					.then(() => matchMutate(REGEX_BACKEND_BESTILLINGER))
					.then(setIsLoading(false))
					.then(setOpen(false))
				break
			case malTyper.PERSON:
				DollyApi.opprettMalFraPerson(id, nyttMalnavn)
					.then(() => matchMutate(REGEX_BACKEND_GRUPPER))
					.then(setIsLoading(false))
					.then(setOpen(false))
				break
			case malTyper.TENORSOEK:
			case malTyper.DOLLYSOEK: {
				const aapning = aapningRef.current
				const erSammeAapning = () => aapning === aapningRef.current
				setFeilmelding(null)
				opprettSoekMal(soekMalTypeForMalType[malType], verdier, nyttMalnavn)
					?.then(() => matchMutate(REGEX_TEMPLATE_SEARCH_MALER))
					.then(() => erSammeAapning() && setOpen(false))
					.catch(
						(error: SoekMalFeil) => erSammeAapning() && setFeilmelding(soekMalFeilmelding(error)),
					)
					.finally(() => erSammeAapning() && setIsLoading(false))
				break
			}
			default:
				setIsLoading(false)
				setOpen(false)
				break
		}
	}

	let topic
	switch (malType) {
		case malTyper.ORGANISASJON:
			topic = 'organisasjon'
			break
		case malTyper.BESTILLING:
			topic = 'bestilling'
			break
		case malTyper.PERSON:
			topic = 'person'
			break
		case malTyper.TENORSOEK:
		case malTyper.DOLLYSOEK:
			topic = 'søk'
			break
	}

	return (
		<Dialog open={open} onOpenChange={setOpen}>
			<Dialog.Popup initialFocusTo={inputRef}>
				<Dialog.Header>
					<Dialog.Title>Opprett mal fra {topic}</Dialog.Title>
				</Dialog.Header>
				<Dialog.Body>
					<FormProvider {...formMethods}>
						<form id="mal-form" onSubmit={formMethods.handleSubmit(lagreMal)}>
							<TextField
								label="Navn på mal"
								onChange={(e) => setMalnavn(e.target.value)}
								ref={inputRef}
								error={feilmelding}
								description={
									erSoekMal
										? 'Har du allerede en søkemal med samme navn, blir den erstattet.'
										: undefined
								}
							/>
						</form>
					</FormProvider>
				</Dialog.Body>
				<Dialog.Footer>
					<Dialog.CloseTrigger>
						<Button type="button" variant="secondary">
							Avbryt
						</Button>
					</Dialog.CloseTrigger>
					<Button form="mal-form" loading={isLoading} disabled={nyttMalnavn === ''}>
						Lagre mal
					</Button>
				</Dialog.Footer>
			</Dialog.Popup>
		</Dialog>
	)
}
