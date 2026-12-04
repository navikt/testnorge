import Title from '../../components/title'
import { Hjelpetekst } from '@/components/hjelpetekst/Hjelpetekst'
import { bottom } from '@popperjs/core'
import { dollySoekLocalStorageKey, SoekForm } from '@/pages/dollySoek/SoekForm'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import * as _ from 'lodash-es'
import { getDollySoekInitialValues } from '@/pages/dollySoek/dollySoekInitialValues'
import { dollySoekSideStoerrelseLocalStorageKey } from '@/utils/constants/localStorage'
import { SoekMalVelger } from '@/components/ui/soekMaler/SoekMalVelger'
import { SoekMalTyper } from '@/components/ui/soekMaler/soekMalTyper'
import { fraDollySoekMal } from '@/pages/dollySoek/dollySoekMal'

export default () => {
	const localStorageValue = localStorage.getItem(dollySoekLocalStorageKey)
	const storedPageSize = localStorage.getItem(dollySoekSideStoerrelseLocalStorageKey)
	const parsedStoredValue = localStorageValue ? JSON.parse(localStorageValue) : null

	const initialValues = parsedStoredValue
		? {
				...parsedStoredValue,
				antall: storedPageSize ? Number(storedPageSize) : parsedStoredValue.antall,
			}
		: getDollySoekInitialValues()

	const initialValuesClone = _.cloneDeep(initialValues)
	const formMethods = useForm({
		mode: 'onChange',
		defaultValues: initialValuesClone,
	})

	const [formRequest, setFormRequest] = useState(initialValues)

	const setRequest = (request: any) => {
		localStorage.setItem(dollySoekLocalStorageKey, JSON.stringify(request))
		setFormRequest(request)
	}

	const { watch, reset } = formMethods
	const values = watch()

	const handleChange = (value: any, path: string) => {
		const updatedRequest = { ...values, side: 0, seed: null }
		_.set(updatedRequest, path, value)
		reset(updatedRequest)
		setRequest(updatedRequest)
	}

	const handleChangeList = (value: any, path: string) => {
		const list = value?.map((item: any) => item.value ?? item)
		const updatedRequest = { ...values, [path]: list, side: 0, seed: null }
		reset(updatedRequest)
		setRequest(updatedRequest)
	}

	const velgSoekMal = (soekKriterier: Record<string, unknown>) => {
		const request = fraDollySoekMal(soekKriterier ?? {}, values.antall)
		reset(request)
		setRequest(request)
	}

	return (
		<div>
			<div className="flexbox--align-center--justify-start">
				<Title title="Søk etter personer i Dolly" />
				<Hjelpetekst placement={bottom}>
					Her kan du søke etter personer i Dolly ut fra ulike søkekriterier. Slik kan du gjenbruke
					eksisterende personer til nye formål.
				</Hjelpetekst>
			</div>
			<SoekMalVelger soekType={SoekMalTyper.DOLLY} velgMal={velgSoekMal} />
			<SoekForm
				formMethods={formMethods}
				localStorageValue={localStorageValue}
				handleChange={handleChange}
				handleChangeList={handleChangeList}
				setRequest={setRequest}
				formRequest={formRequest}
			/>
		</div>
	)
}
