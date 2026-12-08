import React, { useState } from 'react'
import { ErrorBoundary } from '@/components/ui/appError/ErrorBoundary'
import { DollyApi } from '@/service/Api'
import { TestComponentSelectors } from '#/mocks/Selectors'
import { Button, TextField } from '@navikt/ds-react'
import { MalType } from '@/pages/maler/Maloversikt'
import {
	endreSoekMal,
	SoekMalFeil,
	soekMalFeilmelding,
} from '@/service/services/templatesearch/TemplateSearch'
import { getSoekMalConfig } from '@/pages/maler/soekMalConfig'

interface EndreMalnavnProps {
	malNavn: string
	id: number
	type: string
	avsluttRedigering: (id: number) => void
}

export const EndreMalnavn = ({ malNavn, id, type, avsluttRedigering }: EndreMalnavnProps) => {
	const [nyttMalnavn, setNyttMalnavn] = useState(malNavn)
	const [feilmelding, setFeilmelding] = useState<string | null>(null)

	const lagreEndring = () => {
		const soekMalKonfig = getSoekMalConfig(type)
		if (soekMalKonfig) {
			setFeilmelding(null)
			return endreSoekMal(soekMalKonfig.soekType, id, nyttMalnavn)
				.then(() => avsluttRedigering(id))
				.catch((error: SoekMalFeil) => setFeilmelding(soekMalFeilmelding(error)))
		}
		switch (type) {
			case MalType.ORGANISASJON:
				return DollyApi.endreMalNavnOrganisasjon(id, nyttMalnavn).then(() => avsluttRedigering(id))
			case MalType.PERSON:
				return DollyApi.endreMalNavn(id, nyttMalnavn).then(() => avsluttRedigering(id))
			default:
				return null
		}
	}

	return (
		<ErrorBoundary>
			<div className="endreMalnavn">
				<TextField
					data-testid={TestComponentSelectors.INPUT_MALER_ENDRE_MALNAVN}
					size={'small'}
					label={'Skriv inn nytt malnavn'}
					hideLabel
					value={nyttMalnavn}
					onChange={(e) => setNyttMalnavn(e.target.value)}
					error={feilmelding}
					className="navnInput"
				/>
				<Button
					data-testid={TestComponentSelectors.BUTTON_MALER_LAGRE_MALNAVN}
					variant={'primary'}
					size={'small'}
					onClick={() => lagreEndring()}
				>
					Lagre
				</Button>
			</div>
		</ErrorBoundary>
	)
}
