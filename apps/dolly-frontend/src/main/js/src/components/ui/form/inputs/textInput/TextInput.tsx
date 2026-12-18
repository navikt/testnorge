import React, { useCallback, useEffect, useRef, useState } from 'react'
import cn from 'classnames'
import styled from 'styled-components'
import { useFormContext } from 'react-hook-form'
import * as _ from 'lodash-es'

import { Label } from '@/components/ui/form/inputs/label/Label'
import { InputWrapper } from '@/components/ui/form/inputWrapper/InputWrapper'
import { Vis } from '@/components/bestillingsveileder/VisAttributt'
import Icon from '@/components/ui/icon/Icon'
import { ShowErrorContext } from '@/components/bestillingsveileder/ShowErrorContext'

const StyledIcon = styled(Icon)`
	pointer-events: none;
	position: absolute;
	translate: 160px -30px;
`

type TextInputProps = {
	name: string
	label?: React.ReactNode
	info?: string
	title?: string
	placeholder?: string
	defaultValue?: string
	value?: string
	fieldName?: string
	type?: 'text' | 'number'
	size?: 'small' | 'medium' | 'large' | 'xlarge' | 'xxlarge'
	className?: string
	icon?: string
	isDisabled?: boolean
	readOnly?: boolean
	autoFocus?: boolean
	manualError?: string
	visHvisAvhuket?: boolean
	style?: React.CSSProperties
	'data-testid'?: string
	useOnChange?: boolean
	useControlled?: boolean
	updateFormOnBlur?: boolean
	step?: number
	onChange?: (event: React.ChangeEvent<HTMLInputElement>) => void
	onBlur?: (event: React.FocusEvent<HTMLInputElement>) => void
	onClick?: (event: React.MouseEvent<HTMLInputElement>) => void
	onFocus?: (event: React.FocusEvent<HTMLInputElement>) => void
	onKeyDown?: (event: React.KeyboardEvent<HTMLInputElement>) => void
	onSubmit?: () => void
	afterChange?: (event: React.FocusEvent<HTMLInputElement>) => void
}

export const TextInput = ({
	placeholder = 'Ikke spesifisert',
	name,
	fieldName,
	className,
	icon,
	isDisabled,
	autoFocus,
	type = 'text',
	value,
	defaultValue,
	style,
	'data-testid': dataTestId,
	useControlled = false,
	updateFormOnBlur = false,
	step = undefined,
	...props
}: TextInputProps) => {
	'use no memo' // Skip compilation for this component
	const { register, formState, setValue, watch } = useFormContext() || {}
	const { showError } = React.useContext(ShowErrorContext) || {}

	const registerRef = useRef<{ onChange?: any; onBlur?: any }>({})

	useEffect(() => {
		if (name && register) {
			const { onChange, onBlur } = register(name)
			registerRef.current = { onChange, onBlur }
		}
	}, [name, register])

	const initialValue = value ?? defaultValue ?? (name ? watch(name) || '' : '')
	const [fieldValue, setFieldValue] = useState(initialValue)
	const validateTimeoutRef = useRef<NodeJS.Timeout | null>(null)

	const formValue = name ? watch(name) : undefined

	const isTouched =
		formState?.touchedFields &&
		((fieldName && _.has(formState.touchedFields, fieldName)) ||
			(name && _.has(formState.touchedFields, name)))

	const hasSubmitted = formState?.isSubmitted || formState?.submitCount > 0

	const error =
		formState?.errors &&
		(_.get(formState.errors, `manual.${name}`) ||
			_.get(formState.errors, name) ||
			(fieldName && _.get(formState.errors, fieldName)))

	const shouldShowError = (error && (showError || isTouched || hasSubmitted)) || !!props.manualError

	useEffect(() => {
		if (value !== undefined) {
			setFieldValue(value)
		} else if (!name) {
			setFieldValue('')
		}
	}, [value])

	useEffect(() => {
		if (value === undefined && name) {
			setFieldValue(formValue ?? '')
		}
	}, [formValue, name])

	const handleChange = useCallback(
		(e: React.ChangeEvent<HTMLInputElement>) => {
			const newValue = e.target.value
			setFieldValue(newValue)

			if (updateFormOnBlur) {
				props.onChange?.(e)
				return
			}

			// Update form without validation during typing
			if (name && setValue) {
				setValue(name, newValue, { shouldDirty: true, shouldValidate: false })
			}

			registerRef.current.onChange?.(e)
			props.onChange?.(e)

			if (validateTimeoutRef.current) {
				clearTimeout(validateTimeoutRef.current)
			}

			validateTimeoutRef.current = setTimeout(() => {
				if (name && setValue) {
					setValue(name, newValue, { shouldValidate: true })
				}
			}, 400) // Validate after inactivity
		},
		[name, setValue, props.onChange, updateFormOnBlur],
	)

	const handleBlur = useCallback(
		(e: React.FocusEvent<HTMLInputElement>) => {
			if (validateTimeoutRef.current) {
				clearTimeout(validateTimeoutRef.current)
				validateTimeoutRef.current = null
			}

			registerRef.current.onBlur?.(e)
			props.onBlur?.(e)

			if (name && setValue) {
				setValue(name, fieldValue, {
					shouldValidate: true,
					...(updateFormOnBlur && { shouldDirty: true }),
				})
			}

			props.afterChange?.(e)
		},
		[name, setValue, fieldValue, props.onBlur, props.afterChange, updateFormOnBlur],
	)

	useEffect(() => {
		return () => {
			if (validateTimeoutRef.current) {
				clearTimeout(validateTimeoutRef.current)
			}
		}
	}, [])

	const inputClassNames = cn('skjemaelement__input', className, {
		'skjemaelement__input--harFeil': shouldShowError,
	})

	return (
		<>
			<input
				id={name}
				name={name}
				value={fieldValue || ''}
				type={type}
				disabled={isDisabled}
				autoFocus={autoFocus}
				className={inputClassNames}
				placeholder={placeholder}
				onChange={handleChange}
				onBlur={handleBlur}
				onClick={props.onClick}
				onFocus={props.onFocus}
				title={props.title}
				onKeyDown={props.onKeyDown}
				style={style}
				data-testid={dataTestId}
				readOnly={props.readOnly}
				step={step}
			/>

			{icon && (
				<div style={{ height: '0' }}>
					<StyledIcon fontSize="1.5rem" kind={icon} />
				</div>
			)}
		</>
	)
}

export const DollyTextInput = (props: TextInputProps) => (
	<InputWrapper {...props}>
		<Label
			name={props.name}
			label={props.label || ''}
			info={props.info}
			manualError={props.manualError}
		>
			<TextInput {...props} />
		</Label>
	</InputWrapper>
)

export const FormTextInput = ({ visHvisAvhuket = true, ...props }: TextInputProps) =>
	visHvisAvhuket ? (
		<Vis attributt={props.name}>
			<DollyTextInput {...props} />
		</Vis>
	) : (
		<DollyTextInput {...props} />
	)
