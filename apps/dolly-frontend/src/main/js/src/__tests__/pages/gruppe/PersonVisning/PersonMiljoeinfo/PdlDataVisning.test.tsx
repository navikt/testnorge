import React from 'react'
import { fireEvent, render, screen } from '@testing-library/react'
import { vi } from 'vitest'
import { PdlDataVisning } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlDataVisning'
import { usePdlMiljoeinfo } from '@/utils/hooks/usePdlPerson'
import { PdlData } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlDataTyper'

vi.mock('@/utils/hooks/usePdlPerson', () => ({
	usePdlMiljoeinfo: vi.fn(),
}))

vi.mock('@/components/fagsystem/pdl/visning/PdlVisning', () => ({
	PdlVisning: () => null,
}))

vi.mock('@/components/ui/button/DollyTooltip', () => ({
	default: ({
		children,
		externalOnVisibleChange,
	}: {
		children: React.ReactNode
		externalOnVisibleChange?: (visible: boolean) => void
	}) => (
		<div data-testid="tooltip-trigger" onMouseEnter={() => externalOnVisibleChange?.(true)}>
			{children}
		</div>
	),
}))

const mockUsePdlMiljoeinfo = vi.mocked(usePdlMiljoeinfo)
const ident = '12345678901'

describe('PdlDataVisning', () => {
	beforeEach(() => {
		mockUsePdlMiljoeinfo.mockReset()
		mockUsePdlMiljoeinfo.mockReturnValue({
			pdlData: undefined,
			loading: false,
			error: undefined,
		})
	})

	it('should not fetch before hover', () => {
		render(<PdlDataVisning ident={ident} bankIdBruker />)

		expect(mockUsePdlMiljoeinfo).toHaveBeenCalled()
		expect(mockUsePdlMiljoeinfo.mock.calls.every((call) => call[2] === false)).toBe(true)
		expect(screen.getByRole('button', { name: /^PDL,/ })).toHaveClass('miljoe-knapp--ikkeHentet')
	})

	it('should fetch and show funnet after hover when person exists', () => {
		mockUsePdlMiljoeinfo.mockImplementation((_ident, _hentQ1, shouldFetch) => ({
			pdlData: shouldFetch ? ({ hentPerson: {} } as PdlData) : undefined,
			loading: false,
			error: undefined,
		}))
		render(<PdlDataVisning ident={ident} bankIdBruker />)

		fireEvent.mouseEnter(screen.getByTestId('tooltip-trigger'))

		expect(screen.getByRole('button', { name: /^PDL,/ })).toHaveClass('miljoe-knapp--funnet')
		expect(mockUsePdlMiljoeinfo).toHaveBeenCalledWith(ident, false, true)
	})

	it.each([
		['person is missing', undefined, undefined],
		['an error is set', undefined, new Error('Noe gikk galt')],
	])('should show feil after hover when %s', (_scenario, pdlData, error) => {
		mockUsePdlMiljoeinfo.mockReturnValue({
			pdlData,
			loading: false,
			error,
		})
		render(<PdlDataVisning ident={ident} bankIdBruker />)

		fireEvent.mouseEnter(screen.getByTestId('tooltip-trigger'))

		expect(screen.getByRole('button', { name: /^PDL,/ })).toHaveClass('miljoe-knapp--feil')
	})

	it('should show laster while loading', () => {
		mockUsePdlMiljoeinfo.mockReturnValue({
			pdlData: undefined,
			loading: true,
			error: undefined,
		})
		render(<PdlDataVisning ident={ident} bankIdBruker />)

		fireEvent.mouseEnter(screen.getByTestId('tooltip-trigger'))

		expect(screen.getByRole('button', { name: /^PDL,/ })).toHaveClass('miljoe-knapp--laster')
	})

	it.each([
		[false, 'prod', true],
		[true, 'q1', true],
		[true, 'prod', false],
	])(
		'should render Q1 according to bankIdBruker and miljoe (%s, %s)',
		(bankIdBruker, miljoe, shouldRenderQ1) => {
			render(<PdlDataVisning ident={ident} bankIdBruker={bankIdBruker} miljoe={miljoe} />)

			const q1Button = screen.queryByRole('button', { name: /^Q1,/ })
			if (shouldRenderQ1) {
				expect(q1Button).toBeInTheDocument()
				expect(mockUsePdlMiljoeinfo).toHaveBeenCalledWith(ident, true, false)
			} else {
				expect(q1Button).not.toBeInTheDocument()
				expect(mockUsePdlMiljoeinfo.mock.calls.every((call) => call[1] !== true)).toBe(true)
			}
		},
	)
})
