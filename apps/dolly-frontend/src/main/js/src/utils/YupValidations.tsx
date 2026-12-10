import * as Yup from 'yup'
import * as _ from 'lodash-es'
import { parseDate } from '@/utils/DataFormatter'
import { isDate } from 'date-fns'
import { convertInputToDate } from '@/components/ui/form/DateFormatUtils'

/**
 * Valideringsmeldinger
 */
export const messages = {
	required: 'Feltet er påkrevd',
	positive: 'Verdien må være større enn 0',
	futureDate: 'Dato kan ikke være i fremtiden',
}

// Dato som kommer fra Maler er av typen String
export const requiredDate = Yup.mixed()
	.nullable()
	.test('reqDate', messages.required, (value) => {
		let _value = value
		if (_.isString(value)) _value = parseDate(_value)
		return isDate(_value)
	})

export const notFutureDate = Yup.mixed()
	.nullable()
	.test('notFutureDate', messages.futureDate, (value, context) => {
		if (value == null || value === '') return true

		const norwegianDate = typeof value === 'string' && /^\d{2}\.\d{2}\.\d{4}$/.test(value)
		const date =
			typeof value === 'string' || isDate(value)
				? convertInputToDate(value, false, norwegianDate ? 'DD.MM.YYYY' : undefined)
				: undefined

		if (!date?.isValid()) {
			return context.createError({ message: 'Ugyldig dato-format' })
		}
		return !date.isAfter(new Date(), 'day')
	})

export const requiredNotFutureDate = notFutureDate
	.required(messages.required)
	.test('reqDate', messages.required, (value) => value !== '')

export const requiredString = Yup.string().required(messages.required)
export const requiredBoolean = Yup.boolean().required(messages.required)
export const requiredNumber = Yup.number().required(messages.required)

export const ifPresent = (key, schema) =>
	Yup.mixed().when(key, (_val, _foo, resolveOptions) => {
		return _.isUndefined(resolveOptions.value) ? Yup.mixed().notRequired() : schema
	})

export const ifNotBlank = (key, schema) =>
	Yup.mixed().when(key, {
		is: (v) => !_.isNull(v) && !_.isEmpty(v),
		then: () => schema,
		otherwise: () => Yup.mixed().notRequired(),
	})
