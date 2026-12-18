import * as React from 'react'
import type { TooltipProps as RcTooltipProps } from 'rc-tooltip'
import * as RcTooltip from 'rc-tooltip'
import { Tooltip, TooltipProps } from '@navikt/ds-react'
import { TestComponentSelectors } from '#/mocks/Selectors'

type DollyTooltipProps = TooltipProps & {
	useExternalTooltip?: boolean
	testLocator?: string
	align?: any
	overlayStyle?: any
	externalTrigger?: RcTooltipProps['trigger']
	externalMouseEnterDelay?: RcTooltipProps['mouseEnterDelay']
	externalMouseLeaveDelay?: RcTooltipProps['mouseLeaveDelay']
	externalPopupVisible?: RcTooltipProps['popupVisible']
	externalOnVisibleChange?: RcTooltipProps['onVisibleChange']
	externalShowOnFocus?: boolean
}

const DollyTooltip = ({
	useExternalTooltip = false,
	content,
	children,
	testLocator = null as unknown as TestComponentSelectors,
	externalTrigger,
	externalMouseEnterDelay,
	externalMouseLeaveDelay,
	externalPopupVisible,
	externalOnVisibleChange,
	externalShowOnFocus = false,
	...rest
}: DollyTooltipProps) => {
	const [internalPopupVisible, setInternalPopupVisible] = React.useState(false)
	const triggerWrapperRef = React.useRef<HTMLSpanElement>(null)
	const popupRef = React.useRef<HTMLDivElement>(null)
	const isControlled = externalPopupVisible !== undefined
	const popupVisible = isControlled ? externalPopupVisible : internalPopupVisible

	const handleVisibleChange = (visible: boolean) => {
		if (!isControlled) {
			setInternalPopupVisible(visible)
		}
		externalOnVisibleChange?.(visible)
	}

	const erInnenforTooltip = (target: EventTarget | null) =>
		target instanceof Node &&
		(triggerWrapperRef.current?.contains(target) ||
			popupRef.current?.closest('.rc-tooltip')?.contains(target))

	const handlePointerDownOutside = React.useEffectEvent((event: PointerEvent) => {
		if (!erInnenforTooltip(event.target)) {
			handleVisibleChange(false)
		}
	})

	React.useEffect(() => {
		if (!externalShowOnFocus || !popupVisible) {
			return
		}
		document.addEventListener('pointerdown', handlePointerDownOutside)
		return () => document.removeEventListener('pointerdown', handlePointerDownOutside)
	}, [externalShowOnFocus, popupVisible])

	if (!content) {
		return <>{children}</>
	}

	const handleBlur = (event: React.FocusEvent) => {
		const nextTarget = event.relatedTarget
		if (nextTarget instanceof Element && !erInnenforTooltip(nextTarget)) {
			handleVisibleChange(false)
		}
	}

	const handleKeyDown = (event: React.KeyboardEvent) => {
		if (event.key === 'Escape') {
			handleVisibleChange(false)
		}
	}

	const triggerProps = externalShowOnFocus
		? {
				showAction: ['hover', 'focus'],
				hideAction: ['hover'],
				popupVisible,
				onVisibleChange: handleVisibleChange,
			}
		: {
				trigger: externalTrigger,
				popupVisible: externalPopupVisible,
				onVisibleChange: externalOnVisibleChange,
			}

	return useExternalTooltip ? (
		<span
			ref={triggerWrapperRef}
			data-testid={testLocator}
			onBlur={externalShowOnFocus ? handleBlur : undefined}
			onKeyDown={externalShowOnFocus || isControlled ? handleKeyDown : undefined}
		>
			<RcTooltip.default
				overlay={
					externalShowOnFocus || isControlled ? <div ref={popupRef}>{content}</div> : content
				}
				placement="top"
				mouseEnterDelay={externalMouseEnterDelay}
				mouseLeaveDelay={externalMouseLeaveDelay}
				{...triggerProps}
				{...rest}
			>
				{children}
			</RcTooltip.default>
		</span>
	) : (
		<span data-testid={testLocator}>
			<Tooltip content={content} placement="top" delay={0.1} {...rest}>
				{children}
			</Tooltip>
		</span>
	)
}

DollyTooltip.displayname = 'DollyTooltip'

export default DollyTooltip
