import { Vis } from '@/components/bestillingsveileder/VisAttributt'
import Panel from '@/components/ui/panel/Panel'
import { erForsteEllerTest, usePanelError } from '@/components/ui/form/formUtils'
import { FormDollyFieldArray } from '@/components/ui/form/fieldArray/DollyFieldArray'
import React from 'react'
import { ErrorBoundary } from '@/components/ui/appError/ErrorBoundary'
import { useFormContext } from 'react-hook-form'
import { validation } from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/form/validation'
import { GrunnlagArrayForm } from './GrunnlagArrayForm'
import { FormSelect } from '@/components/ui/form/inputs/select/Select'
import { getYearRangeOptions } from '@/utils/DataFormatter'
import { FormCheckbox } from '@/components/ui/form/inputs/checbox/Checkbox'
import { DollyDatepicker } from '@/components/ui/form/inputs/datepicker/Datepicker'
import { useSummertSkattegrunnlagVeiledning } from '@/utils/hooks/useSigrunstub'
import {InfoCard} from '@navikt/ds-react'
import {
	getGyldigeRegler,
	grunnlagListerMedOppgjoerstype,
} from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/veiledning'
import {ExclamationmarkTriangleIcon} from "@navikt/aksel-icons";

export const getInitialSummertSkattegrunnlag = () => {
	return {
		inntektsaar: null,
		ajourholdstidspunkt: new Date(),
		grunnlag: [],
		kildeskattPaaLoennGrunnlag: [],
		skatteoppgjoersdato: new Date(),
		skjermet: false,
		stadie: '',
		svalbardGrunnlag: [],
	}
}

export const getInitialGrunnlag = () => {
	return {
		andelOverfoertFraBarn: null,
		beloep: 0,
		kategori: '',
		tekniskNavn: '',
		spesifisering: [],
	}
}

export const sigrunstubSummertSkattegrunnlagAttributt = 'sigrunstubSummertSkattegrunnlag'
export const stadieKodeverk = 'Skattegrunnlag stadie'

export const SigrunstubSummertSkattegrunnlagForm = () => {
	const formMethods = useFormContext()

	const {
		veiledningRegler,
		loading: veiledningLoading,
		error: veiledningError,
	} = useSummertSkattegrunnlagVeiledning()

	const nullstillUgyldigeGrunnlag = (path: string, inntektsaar?: number | string | null) => {
		if (veiledningRegler.length === 0) {
			return
		}
		grunnlagListerMedOppgjoerstype.forEach(({ navn, oppgjoerstype }) => {
			const gyldigeTekniskeNavn = getGyldigeRegler(
				veiledningRegler,
				oppgjoerstype,
				inntektsaar,
			).map((regel) => regel.tekniskNavn)
			const grunnlagListe = formMethods.getValues(`${path}.${navn}`) ?? []
			grunnlagListe.forEach((grunnlag: { tekniskNavn?: string }, idx: number) => {
				if (grunnlag?.tekniskNavn && !gyldigeTekniskeNavn.includes(grunnlag.tekniskNavn)) {
					const grunnlagPath = `${path}.${navn}.${idx}`
					formMethods.setValue(`${grunnlagPath}.tekniskNavn`, '')
					formMethods.setValue(`${grunnlagPath}.kategori`, '')
					formMethods.setValue(`${grunnlagPath}.spesifisering`, [])
				}
			})
		})
	}

	return (
		<Vis attributt={sigrunstubSummertSkattegrunnlagAttributt}>
			<Panel
				heading="Summert skattegrunnlag (Sigrun)"
				hasErrors={usePanelError(sigrunstubSummertSkattegrunnlagAttributt)}
				iconType="sigrun"
				startOpen={erForsteEllerTest(formMethods.getValues(), [
					sigrunstubSummertSkattegrunnlagAttributt,
				])}
			>
				<ErrorBoundary>
					{veiledningError && (
						<InfoCard data-color="warning" size="small" style={{ marginBottom: '15px' }}>
							<InfoCard.Message icon={<ExclamationmarkTriangleIcon aria-hidden />}>
							Kunne ikke hente gyldige kombinasjoner fra Sigrunstub. Prøv å laste siden på nytt.
							</InfoCard.Message>
						</InfoCard>
					)}
					<FormDollyFieldArray
						name={sigrunstubSummertSkattegrunnlagAttributt}
						header="Summert skattegrunnlag"
						newEntry={getInitialSummertSkattegrunnlag()}
						canBeEmpty={false}
					>
						{(path: string) => {
							const inntektsaar = formMethods.watch(`${path}.inntektsaar`)
							const grunnlagProps = { inntektsaar, veiledningRegler, veiledningLoading }
							return (
								<>
									<div className="flexbox--flex-wrap">
										<FormSelect
											name={`${path}.inntektsaar`}
											defaultValue={
												formMethods.getValues(`${path}.inntektsaar`) &&
												parseInt(formMethods.getValues(`${path}.inntektsaar`))
											}
											label="Inntektsår"
											options={getYearRangeOptions(2017, new Date().getFullYear())}
											isClearable={false}
											afterChange={(selected: { value: number } | null) =>
												nullstillUgyldigeGrunnlag(path, selected?.value)
											}
										/>
										<DollyDatepicker
											name={`${path}.ajourholdstidspunkt`}
											label="Ajourholdstidspunkt"
										/>
										<DollyDatepicker
											name={`${path}.skatteoppgjoersdato`}
											label="Skatteoppgjørsdato"
										/>
										<FormSelect
											name={`${path}.stadie`}
											kodeverk={stadieKodeverk}
											label="Stadie"
											isClearable={false}
										/>
										<FormCheckbox name={`${path}.skjermet`} label="Skjermet" />
									</div>

									<GrunnlagArrayForm
										path={`${path}.grunnlag`}
										header="Grunnlag"
										oppgjoerstype="fastland"
										{...grunnlagProps}
									/>

									<GrunnlagArrayForm
										path={`${path}.kildeskattPaaLoennGrunnlag`}
										header="Kildeskatt på lønnsgrunnlag"
										oppgjoerstype="kildeskattPaaLoenn"
										{...grunnlagProps}
									/>

									<GrunnlagArrayForm
										path={`${path}.svalbardGrunnlag`}
										header="Svalbard grunnlag"
										oppgjoerstype="svalbard"
										{...grunnlagProps}
									/>
								</>
							)
						}}
					</FormDollyFieldArray>
				</ErrorBoundary>
			</Panel>
		</Vis>
	)
}

SigrunstubSummertSkattegrunnlagForm.validation = validation
