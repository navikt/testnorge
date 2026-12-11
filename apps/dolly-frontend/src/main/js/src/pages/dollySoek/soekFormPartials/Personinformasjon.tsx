import { FormSelect } from '@/components/ui/form/inputs/select/Select'
import { SelectOptionsManager as Options } from '@/service/SelectOptions'
import React, { SyntheticEvent } from 'react'
import { AdresseKodeverk } from '@/config/kodeverk'
import { FormTextInput } from '@/components/ui/form/inputs/textInput/TextInput'
import { FormCheckbox } from '@/components/ui/form/inputs/checbox/Checkbox'
import { TestComponentSelectors } from '#/mocks/Selectors'
import { Hjelpetekst } from '@/components/hjelpetekst/Hjelpetekst'
import { SoekKategori } from '@/components/ui/soekForm/SoekFormWrapper'
import { personPath } from '../SoekForm'
import { useFormContext } from 'react-hook-form'
import { codeToNorskLabel } from '@/utils/DataFormatter'

export const Personinformasjon = ({ handleChange, setRequest }: any) => {
	const formMethods = useFormContext()
	const { watch, reset } = formMethods
	const values = watch()

	return (
		<SoekKategori>
			<FormSelect
				classNamePrefix="select-kjoenn"
				name={`${personPath}.kjoenn`}
				options={Options('kjoenn')}
				size="small"
				placeholder="Velg kjønn ..."
				onChange={(val: SyntheticEvent) =>
					handleChange((val as any)?.value || null, `${personPath}.kjoenn`)
				}
			/>
			<FormSelect
				name={`${personPath}.personStatus`}
				options={Options('personstatus')}
				size="medium"
				placeholder="Velg personstatus ..."
				onChange={(val: SyntheticEvent) =>
					handleChange((val as any)?.value || null, `${personPath}.personStatus`)
				}
			/>
			<FormSelect
				name={`${personPath}.statsborgerskap`}
				kodeverk={AdresseKodeverk.StatsborgerskapLand}
				size="medium"
				placeholder="Velg statsborgerskap ..."
				onChange={(val: SyntheticEvent) =>
					handleChange((val as any)?.value || null, `${personPath}.statsborgerskap`)
				}
			/>
			<FormTextInput
				name={`${personPath}.antallStatsborgerskap`}
				placeholder="Antall statsborgerskap..."
				type="number"
				size="medium"
				onBlur={(val: SyntheticEvent) =>
					handleChange(val?.target?.value || null, `${personPath}.antallStatsborgerskap`)
				}
			/>
			<div style={{ margin: '5px 20px 0 -20px' }}>
				<Hjelpetekst>
					Minimum antall statsborgerskap. Eks: "2" gir treff på personer med to eller flere
					statsborgerskap.
				</Hjelpetekst>
			</div>
			<FormTextInput
				name={`${personPath}.alderFom`}
				useControlled={true}
				placeholder="Skriv inn alder f.o.m ..."
				type="number"
				onBlur={(val: SyntheticEvent) =>
					handleChange(val?.target?.value || null, `${personPath}.alderFom`)
				}
			/>
			<FormTextInput
				name={`${personPath}.alderTom`}
				placeholder="Skriv inn alder t.o.m ..."
				type="number"
				onBlur={(val: any) => handleChange(val?.target?.value || null, `${personPath}.alderTom`)}
			/>
			<FormCheckbox
				name={`${personPath}.erLevende`}
				label="Er levende"
				onChange={(val: any) => handleChange(val.target.checked, `${personPath}.erLevende`)}
				disabled={watch(`${personPath}.erDoed`)}
			/>
			<FormCheckbox
				name={`${personPath}.erDoed`}
				label="Er død"
				onChange={(val: any) => handleChange(val.target.checked, `${personPath}.erDoed`)}
				disabled={watch(`${personPath}.erLevende`)}
			/>
			<FormCheckbox
				data-testid={TestComponentSelectors.TOGGLE_HAR_VERGE}
				name={`${personPath}.harVerge`}
				label="Har verge"
				onChange={(val: any) => handleChange(val.target.checked, `${personPath}.harVerge`)}
			/>
			<FormCheckbox
				name={`${personPath}.harInnflytting`}
				label="Har innflytting"
				onChange={(val: any) => handleChange(val.target.checked, `${personPath}.harInnflytting`)}
			/>
			<FormCheckbox
				name={`${personPath}.harUtflytting`}
				label="Har utflytting"
				onChange={(val: any) => handleChange(val.target.checked, `${personPath}.harUtflytting`)}
			/>
			<FormCheckbox
				name={`${personPath}.harSikkerhetstiltak`}
				label="Har sikkerhetstiltak"
				onChange={(val: any) =>
					handleChange(val.target.checked, `${personPath}.harSikkerhetstiltak`)
				}
			/>
			<FormCheckbox
				name={`${personPath}.harTilrettelagtKommunikasjon`}
				label="Har tilrettelagt kommunikasjon"
				onChange={(val: any) =>
					handleChange(val.target.checked, `${personPath}.harTilrettelagtKommunikasjon`)
				}
			/>
			<FormCheckbox
				name={`${personPath}.harSkjerming`}
				label="Har skjerming / er egenansatt"
				checked={watch('registreRequest')?.includes('SKJERMING')}
				onChange={(val: any) => {
					const registreValues = val.target.checked
						? [...watch('registreRequest'), 'SKJERMING']
						: watch('registreRequest')?.filter((item: string) => item !== 'SKJERMING')
					const updatedRequest = {
						...values,
						registreRequest: registreValues,
						side: 0,
						seed: null,
					}
					reset(updatedRequest)
					setRequest(updatedRequest)
				}}
			/>
			<div style={{ marginLeft: '-20px', marginTop: '3px' }}>
				<Hjelpetekst>Tilsvarer søk på Skjermingsregisteret under fagsystemer.</Hjelpetekst>
			</div>
		</SoekKategori>
	)
}
