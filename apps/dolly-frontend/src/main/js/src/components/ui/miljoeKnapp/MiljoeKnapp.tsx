import * as React from 'react'
import styled from 'styled-components'
import { Loader } from '@navikt/ds-react'
import { CheckmarkCircleFillIcon, XMarkOctagonFillIcon } from '@navikt/aksel-icons'

export type MiljoeStatus = 'ikkeHentet' | 'laster' | 'funnet' | 'feil'

export interface MiljoeKnappProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
	label: string
	status: MiljoeStatus
	ref?: React.Ref<HTMLButtonElement>
}

const statustekster: Record<MiljoeStatus, string> = {
	ikkeHentet: 'ikke hentet, hold pekeren over eller fokuser for å hente',
	laster: 'laster',
	funnet: 'data funnet',
	feil: 'ingen data eller feil ved henting',
}

const fargerolle: Record<MiljoeStatus, 'accent' | 'success' | 'danger'> = {
	ikkeHentet: 'accent',
	laster: 'accent',
	funnet: 'success',
	feil: 'danger',
}

export const MiljoeKnapp = ({ label, status, className, ref, ...props }: MiljoeKnappProps) => {
	const statusindikator = {
		ikkeHentet: null,
		laster: <Loader size="xsmall" variant="inverted" title="Laster" />,
		funnet: <CheckmarkCircleFillIcon aria-hidden />,
		feil: <XMarkOctagonFillIcon aria-hidden />,
	}[status]

	return (
		<StyledMiljoeKnapp
			{...props}
			ref={ref}
			type="button"
			$rolle={fargerolle[status]}
			className={`miljoe-knapp miljoe-knapp--${status}${className ? ` ${className}` : ''}`}
			aria-label={`${label}, ${statustekster[status]}`}
		>
			{label}
			{statusindikator}
		</StyledMiljoeKnapp>
	)
}

const StyledMiljoeKnapp = styled.button<{ $rolle: 'accent' | 'success' | 'danger' }>`
	display: inline-flex;
	align-items: center;
	gap: 4px;
	cursor: pointer;
	border-radius: 4px;
	padding: 2px 6px;
	font-family: inherit;
	font-size: 0.8rem;
	margin-right: 10px;
	border: 1px solid ${({ $rolle }) => `var(--ax-border-${$rolle}-strong)`};
	background: ${({ $rolle }) => `var(--ax-bg-${$rolle}-strong)`};
	color: ${({ $rolle }) => `var(--ax-text-${$rolle}-contrast)`};

	&:hover {
		background: ${({ $rolle }) => `var(--ax-bg-${$rolle}-strong-hover)`};
	}

	& .aksel-loader.aksel-loader--xsmall {
		width: 1em;
		height: 1em;
	}

	&:focus-visible {
		outline: 3px solid var(--ax-border-focus);
		outline-offset: 2px;
	}
`
