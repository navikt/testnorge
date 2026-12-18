import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import React from 'react'
import { describe, expect, it, vi } from 'vitest'
import DollyTooltip from '@/components/ui/button/DollyTooltip'
import { MiljoeKnapp } from '@/components/ui/miljoeKnapp/MiljoeKnapp'

type TestDollyTooltipProps = Omit<React.ComponentProps<typeof DollyTooltip>, 'content'> & {
	content: React.ReactNode
}

const TestDollyTooltip = DollyTooltip as React.ComponentType<TestDollyTooltipProps>

type TooltipTestOptions = Pick<
	TestDollyTooltipProps,
	'externalPopupVisible' | 'externalOnVisibleChange' | 'externalTrigger' | 'externalShowOnFocus'
>

const renderTooltip = (tooltipProps: TooltipTestOptions = {}) =>
	render(
		<>
			<TestDollyTooltip
				useExternalTooltip
				externalShowOnFocus
				content={<button>Inni popup</button>}
				{...tooltipProps}
			>
				<MiljoeKnapp label="Q1" status="ikkeHentet" />
			</TestDollyTooltip>
			<button>Utenfor</button>
		</>,
	)

const expectPopupVisible = async (popupText = 'Inni popup') => {
	await screen.findByText(popupText)
	await waitFor(() => {
		expect(screen.getByText(popupText).closest('.rc-tooltip')).not.toHaveClass('rc-tooltip-hidden')
	})
}

const expectPopupHidden = async (popupText = 'Inni popup') => {
	await waitFor(() => {
		const popup = screen.queryByText(popupText)?.closest('.rc-tooltip')
		expect(popup === null || popup?.classList.contains('rc-tooltip-hidden')).toBe(true)
	})
}

describe('DollyTooltip external focus behavior', () => {
	it('should open popup when trigger receives focus', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })

		act(() => trigger.focus())

		await expectPopupVisible()
	})

	it('should keep popup open when focus moves into popup', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()
		const popupButton = screen.getByRole('button', { name: 'Inni popup' })

		fireEvent.blur(trigger, { relatedTarget: popupButton })

		await expectPopupVisible()
	})

	it("should close first popup when focus moves into another tooltip's popup", async () => {
		render(
			<>
				<TestDollyTooltip useExternalTooltip externalShowOnFocus content={<button>Popup A</button>}>
					<button>Trigger A</button>
				</TestDollyTooltip>
				<TestDollyTooltip
					useExternalTooltip
					externalShowOnFocus
					externalPopupVisible
					content={<button>Popup B</button>}
				>
					<button>Trigger B</button>
				</TestDollyTooltip>
			</>,
		)
		const triggerA = screen.getByRole('button', { name: 'Trigger A' })
		act(() => triggerA.focus())
		await expectPopupVisible('Popup A')
		await expectPopupVisible('Popup B')

		fireEvent.blur(triggerA, { relatedTarget: screen.getByRole('button', { name: 'Popup B' }) })

		await expectPopupHidden('Popup A')
		await expectPopupVisible('Popup B')
	})

	it('should keep popup open when blur has no related target', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()

		fireEvent.blur(trigger, { relatedTarget: null })

		await expectPopupVisible()
	})

	it('should close popup when focus moves outside', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()

		fireEvent.blur(trigger, { relatedTarget: screen.getByRole('button', { name: 'Utenfor' }) })

		await expectPopupHidden()
	})

	it('should close popup on pointerdown outside', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()

		fireEvent.pointerDown(document.body)

		await expectPopupHidden()
	})

	it('should keep popup open on pointerdown inside popup', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()

		fireEvent.pointerDown(screen.getByRole('button', { name: 'Inni popup' }))

		await expectPopupVisible()
	})

	it('should keep popup open on pointerdown in popup padding', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()

		const popupInner = screen
			.getByRole('button', { name: 'Inni popup' })
			.closest('.rc-tooltip-inner') as HTMLElement
		fireEvent.pointerDown(popupInner)

		await expectPopupVisible()
	})

	it('should close popup on Escape', async () => {
		renderTooltip()
		const trigger = screen.getByRole('button', { name: /Q1/ })
		act(() => trigger.focus())
		await expectPopupVisible()

		fireEvent.keyDown(trigger, { key: 'Escape' })

		await expectPopupHidden()
	})

	it('should call externalOnVisibleChange with false on blur outside when controlled', async () => {
		const externalOnVisibleChange = vi.fn()
		renderTooltip({ externalPopupVisible: true, externalOnVisibleChange })
		const trigger = screen.getByRole('button', { name: /Q1/ })

		fireEvent.blur(trigger, { relatedTarget: screen.getByRole('button', { name: 'Utenfor' }) })

		expect(externalOnVisibleChange).toHaveBeenCalledWith(false)
	})

	it('should call externalOnVisibleChange with false on Escape when controlled without focus trigger', () => {
		const externalOnVisibleChange = vi.fn()
		renderTooltip({
			externalPopupVisible: true,
			externalOnVisibleChange,
			externalTrigger: ['click'],
			externalShowOnFocus: false,
		})
		const trigger = screen.getByRole('button', { name: /Q1/ })

		fireEvent.keyDown(trigger, { key: 'Escape' })

		expect(externalOnVisibleChange).toHaveBeenCalledWith(false)
	})
})
