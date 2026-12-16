import React from 'react'
import { fireEvent, render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Request from '@/service/services/Request'
import { SlettArbeidsforhold } from '@/components/fagsystem/aareg/visning/partials/SlettArbeidsforhold'

vi.mock('@/service/services/Request', () => ({ default: { delete: vi.fn() } }))

const bekreftSletting = async () => {
	fireEvent.click(screen.getByRole('button', { name: 'Slett' }))
	fireEvent.click(await screen.findByRole('button', { name: 'Ja, slett' }))
}

describe('SlettArbeidsforhold', () => {
	beforeEach(() => vi.mocked(Request.delete).mockReset())

	it('sletter arbeidsforholdet i miljøet etter bekreftelse', async () => {
		vi.mocked(Request.delete).mockResolvedValueOnce({ ok: true } as Response)
		const onSlettet = vi.fn()
		render(<SlettArbeidsforhold miljo="q1" navArbeidsforholdId={123} onSlettet={onSlettet} />)

		await bekreftSletting()

		expect(Request.delete).toHaveBeenCalledExactlyOnceWith(
			'/testnav-dolly-proxy/aareg/q1/api/v1/arbeidsforhold/123',
		)
		await vi.waitFor(() => expect(onSlettet).toHaveBeenCalledOnce())
	})

	it('viser feilmelding når slettingen feiler', async () => {
		vi.mocked(Request.delete).mockResolvedValueOnce({ ok: false } as Response)
		const onSlettet = vi.fn()
		render(<SlettArbeidsforhold miljo="q2" navArbeidsforholdId={456} onSlettet={onSlettet} />)

		await bekreftSletting()

		expect((await screen.findByRole('alert')).textContent).toMatch(
			/Kunne ikke slette arbeidsforholdet/,
		)
		expect(onSlettet).not.toHaveBeenCalled()
	})
})
