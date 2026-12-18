import { render, screen } from '@testing-library/react'
import React from 'react'
import { describe, expect, it, vi } from 'vitest'
import { OrganisasjonDataVisning } from '@/components/fagsystem/organisasjoner/visning/miljoevisning/OrganisasjonDataVisning'

vi.mock('@/utils/hooks/useOrganisasjonTilgang', () => ({
	useOrganisasjonMiljoe: () => ({ organisasjonMiljoe: undefined }),
}))

vi.mock('@/components/ui/button/DollyTooltip', () => ({
	default: ({ children, content }: { children: React.ReactNode; content: React.ReactNode }) => (
		<div>
			{children}
			<div data-testid="tooltip-content">{content}</div>
		</div>
	),
}))

vi.mock('@/components/enhetstre', () => ({
	Enhetstre: () => null,
	OrgTree: class {
		constructor(_data: unknown, _rootId: string) {}

		find() {
			return undefined
		}
	},
}))

vi.mock('@/components/fagsystem/organisasjoner/visning/Detaljer', () => ({
	Detaljer: () => null,
}))

vi.mock('@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlDataVisning', () => ({
	ApiFeilmelding: ({ feil }: { feil: string }) => <div role="alert">{feil}</div>,
}))

describe('OrganisasjonDataVisning', () => {
	it('should show feil status and error message for an environment with an error', () => {
		render(
			<OrganisasjonDataVisning
				data={{
					q1: { organisasjonsnummer: '1', organisasjonsnavn: 'A' },
					q2: { error: 'Timeout' },
				}}
			/>,
		)

		expect(screen.getByRole('button', { name: /Q1/ })).toHaveClass('miljoe-knapp--funnet')
		expect(screen.getByRole('button', { name: /Q2/ })).toHaveClass('miljoe-knapp--feil')
		expect(screen.getAllByTestId('tooltip-content')[1]).toHaveTextContent('Timeout')
	})
})
