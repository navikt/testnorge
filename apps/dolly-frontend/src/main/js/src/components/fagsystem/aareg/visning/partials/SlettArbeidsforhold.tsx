import React, { useState } from 'react'
import { BekreftSlettDialog } from '@/components/ui/button/SlettDialog/BekreftSlettDialog'
import Request from '@/service/services/Request'

interface SlettArbeidsforholdProps {
	miljo: string
	navArbeidsforholdId: number
	onSlettet: () => unknown
}

export const SlettArbeidsforhold = ({
	miljo,
	navArbeidsforholdId,
	onSlettet,
}: SlettArbeidsforholdProps) => {
	const [sletter, setSletter] = useState(false)
	const [feilmelding, setFeilmelding] = useState('')

	const slett = async () => {
		setSletter(true)
		setFeilmelding('')
		const response = await Request.delete(
			`/testnav-dolly-proxy/aareg/${miljo}/api/v1/arbeidsforhold/${navArbeidsforholdId}`,
		).catch(() => null)
		setSletter(false)
		if (!response?.ok) {
			setFeilmelding('Kunne ikke slette arbeidsforholdet. Prøv igjen senere.')
			return
		}
		onSlettet()
	}

	return (
		<div>
			<BekreftSlettDialog
				tittel="Er du sikker på at du vil slette arbeidsforholdet?"
				beskrivelse={`Du er i ferd med å slette arbeidsforholdet fra Aa-registeret i ${miljo}. Arbeidsforholdet legges inn igjen hvis personen gjenopprettes.`}
				onBekreft={slett}
				disabled={sletter}
			/>
			{feilmelding && (
				<div className="error-message" role="alert">
					{feilmelding}
				</div>
			)}
		</div>
	)
}
