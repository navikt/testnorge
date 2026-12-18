import { render, screen } from '@testing-library/react'
import { MiljoeKnapp, MiljoeStatus } from '@/components/ui/miljoeKnapp/MiljoeKnapp'

const statustekster: Record<MiljoeStatus, string> = {
	ikkeHentet: 'ikke hentet, hold pekeren over eller fokuser for å hente',
	laster: 'laster',
	funnet: 'data funnet',
	feil: 'ingen data eller feil ved henting',
}

describe('MiljoeKnapp', () => {
	it.each(Object.entries(statustekster))(
		'should render the correct button attributes and accessible name for status %s',
		(status, statustekst) => {
			render(<MiljoeKnapp label="PDL" status={status as MiljoeStatus} />)

			const button = screen.getByRole('button', { name: `PDL, ${statustekst}` })

			expect(button).toHaveAttribute('type', 'button')
			expect(button).toHaveClass(`miljoe-knapp--${status}`)
			expect(button).toHaveAccessibleName(`PDL, ${statustekst}`)
		},
	)

	it('should add the extra className', () => {
		render(<MiljoeKnapp label="PDL" status="ikkeHentet" className="custom-class" />)

		expect(screen.getByRole('button', { name: /^PDL,/ })).toHaveClass('custom-class')
	})
})
