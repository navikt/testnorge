import { useFormContext } from 'react-hook-form'
import * as _ from 'lodash-es'
import styled from 'styled-components'
import { FormDollyFieldArray } from '@/components/ui/form/fieldArray/DollyFieldArray'
import { FormSelect } from '@/components/ui/form/inputs/select/Select'
import { FormTextInput } from '@/components/ui/form/inputs/textInput/TextInput'
import { FormCheckbox } from '@/components/ui/form/inputs/checbox/Checkbox'
import { codeToNorskLabel } from '@/utils/DataFormatter'
import { TruncatedText } from '@/components/ui/truncatedText/TruncatedText'
import {
	getInitialSpesifisering,
	getSpesifiseringFelter,
	getSpesifiseringFeltLabel,
	SpesifiseringFelt,
} from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/spesifiseringTyper'

const CheckboxRad = styled.div`
	display: flex;
	flex-wrap: wrap;
	width: 100%;
`

interface SpesifiseringFeltInputProps {
	path: string
	felt: SpesifiseringFelt
}

const SpesifiseringFeltInput = ({ path, felt }: SpesifiseringFeltInputProps) => {
	const name = `${path}.${felt.navn}`
	const label = getSpesifiseringFeltLabel(felt)

	if (felt.type === 'boolean') {
		return <FormCheckbox name={name} label={label} />
	}
	const avkortetLabel = <TruncatedText text={label} />
	if (felt.type === 'heltall' || felt.type === 'desimal') {
		return <FormTextInput name={name} label={avkortetLabel} type="number" size="medium" />
	}
	return <FormTextInput name={name} label={avkortetLabel} size="medium" />
}

interface SpesifiseringArrayFormProps {
	path: string
	gyldigeTyper: Array<string>
}

export const SpesifiseringArrayForm = ({ path, gyldigeTyper }: SpesifiseringArrayFormProps) => {
	const formMethods = useFormContext()

	const typeOptions = gyldigeTyper.map((type) => ({ value: type, label: codeToNorskLabel(type) }))
	const standardType = gyldigeTyper.length === 1 ? gyldigeTyper[0] : ''

	const byttType = (spesifiseringPath: string, nyType: string) => {
		const naavaerendeVerdier = formMethods.getValues(spesifiseringPath) ?? {}
		const initialVerdier = getInitialSpesifisering(nyType)
		formMethods.setValue(spesifiseringPath, {
			...initialVerdier,
			..._.pick(naavaerendeVerdier, Object.keys(initialVerdier)),
			type: nyType,
		})
	}

	return (
		<FormDollyFieldArray
			name={path}
			header="Spesifisering"
			newEntry={getInitialSpesifisering(standardType)}
			canBeEmpty={true}
			whiteBackground={true}
			nested
		>
			{(spesifiseringPath: string, idx: number) => {
				const type = formMethods.watch(`${spesifiseringPath}.type`)
				const felter = getSpesifiseringFelter(type)
				const inputFelter = felter.filter((felt) => felt.type !== 'boolean')
				const checkboxFelter = felter.filter((felt) => felt.type === 'boolean')
				return (
					<div className="flexbox--flex-wrap sigrun-form" key={idx}>
						<FormSelect
							name={`${spesifiseringPath}.type`}
							size={'xxlarge'}
							label="Type"
							options={typeOptions}
							isClearable={false}
							afterChange={(selected: { value: string } | null) =>
								byttType(spesifiseringPath, selected?.value ?? '')
							}
						/>
						{inputFelter.map((felt) => (
							<SpesifiseringFeltInput key={felt.navn} path={spesifiseringPath} felt={felt} />
						))}
						{checkboxFelter.length > 0 && (
							<CheckboxRad>
								{checkboxFelter.map((felt) => (
									<SpesifiseringFeltInput key={felt.navn} path={spesifiseringPath} felt={felt} />
								))}
							</CheckboxRad>
						)}
					</div>
				)
			}}
		</FormDollyFieldArray>
	)
}
