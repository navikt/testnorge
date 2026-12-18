import * as React from 'react'
import { Loader } from '@navikt/ds-react'
import { CheckmarkCircleFillIcon, XMarkOctagonFillIcon } from '@navikt/aksel-icons'
import './MiljoeKnapp.less'

export type MiljoeStatus = 'ikkeHentet' | 'laster' | 'funnet' | 'feil'

export interface MiljoeKnappProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
	label: string
	status: MiljoeStatus
}

const statustekster: Record<MiljoeStatus, string> = {
	ikkeHentet: 'ikke hentet, hold pekeren over eller fokuser for å hente',
	laster: 'laster',
	funnet: 'data funnet',
	feil: 'ingen data eller feil ved henting',
}

export const MiljoeKnapp = React.forwardRef<HTMLButtonElement, MiljoeKnappProps>(
	({ label, status, className, ...props }, ref) => {
		const statusindikator = {
			ikkeHentet: null,
			laster: <Loader size="xsmall" variant="inverted" title="Laster" />,
			funnet: <CheckmarkCircleFillIcon aria-hidden />,
			feil: <XMarkOctagonFillIcon aria-hidden />,
		}[status]

		return (
			<button
				{...props}
				ref={ref}
				type="button"
				className={`miljoe-knapp miljoe-knapp--${status}${className ? ` ${className}` : ''}`}
				aria-label={`${label}, ${statustekster[status]}`}
			>
				{label}
				{statusindikator}
			</button>
		)
	},
)

MiljoeKnapp.displayName = 'MiljoeKnapp'
