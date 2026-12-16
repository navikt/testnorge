import { Link as RouterLink } from 'react-router'
import styled from 'styled-components'

export const HjemGruppeListe = styled.ul`
	list-style: none;
	margin: 0;
	padding: 0;
	border-top: 1px solid var(--ax-border-neutral-subtle);
`

export const HjemSoekLenker = styled(RouterLink)`
	display: flex;
	align-items: center;
	gap: var(--ax-space-12);
	padding: var(--ax-space-12) var(--ax-space-8);
	border-bottom: 1px solid var(--ax-border-neutral-subtle);
	color: var(--ax-text-neutral);
	text-decoration: none;

	&:hover {
		background-color: var(--ax-bg-accent-moderate-hover);
	}

	&:focus-visible {
		outline: 3px solid var(--ax-border-focus);
		outline-offset: -3px;
	}
`

export const HjemListeTekst = styled.span`
	flex: 1;
	min-width: 0;
	overflow: hidden;
	text-overflow: ellipsis;
	white-space: nowrap;
`
