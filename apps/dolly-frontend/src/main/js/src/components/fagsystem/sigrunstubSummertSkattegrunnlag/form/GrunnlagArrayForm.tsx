import { useMemo } from 'react'
import { useFormContext } from 'react-hook-form'
import { FormDollyFieldArray } from '@/components/ui/form/fieldArray/DollyFieldArray'
import { getInitialGrunnlag } from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/form/Form'
import { SpesifiseringArrayForm } from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/form/SpesifiseringArrayForm'
import { FormSelect } from '@/components/ui/form/inputs/select/Select'
import { FormTextInput } from '@/components/ui/form/inputs/textInput/TextInput'
import { useKodeverk } from '@/utils/hooks/useKodeverk'
import { codeToNorskLabel } from '@/utils/DataFormatter'
import {
	getGyldigeRegler,
	getStoettedeSpesifikasjonstyper,
	Oppgjoerstype,
	VeiledningRegel,
} from '@/components/fagsystem/sigrunstubSummertSkattegrunnlag/veiledning'

export const tekniskNavnKodeverk = 'Summert skattegrunnlag'
export const kategoriKodeverk = 'Summert skattegrunnlag - kategori'

type Option = { value: string; label: string }

const getLabel = (kodeverk: Array<Option>, verdi: string) =>
	kodeverk.find((kode) => kode.value === verdi)?.label ?? codeToNorskLabel(verdi) ?? verdi

const getKategoriLabel = (kodeverk: Array<Option>, kategori: string) =>
	!kategori || kategori === '-' ? 'Ingen kategori' : getLabel(kodeverk, kategori)

interface GrunnlagArrayFormProps {
	path: string
	header: string
	oppgjoerstype: Oppgjoerstype
	inntektsaar?: number | string | null
	veiledningRegler: Array<VeiledningRegel>
	veiledningLoading: boolean
}

export const GrunnlagArrayForm = ({
	path,
	header,
	oppgjoerstype,
	inntektsaar,
	veiledningRegler,
	veiledningLoading,
}: GrunnlagArrayFormProps) => {
	const formMethods = useFormContext()
	const { kodeverk: tekniskNavnKodeverkVerdier } = useKodeverk(tekniskNavnKodeverk)
	const { kodeverk: kategoriKodeverkVerdier } = useKodeverk(kategoriKodeverk)

	const gyldigeRegler = useMemo(
		() => getGyldigeRegler(veiledningRegler, oppgjoerstype, inntektsaar),
		[veiledningRegler, oppgjoerstype, inntektsaar],
	)

	const tekniskNavnOptions = useMemo(
		() =>
			gyldigeRegler
				.map((regel) => ({
					value: regel.tekniskNavn,
					label: getLabel(tekniskNavnKodeverkVerdier, regel.tekniskNavn),
				}))
				.sort((a, b) => a.label.localeCompare(b.label, 'nb')),
		[gyldigeRegler, tekniskNavnKodeverkVerdier],
	)

	const finnRegel = (tekniskNavn: string) =>
		gyldigeRegler.find((regel) => regel.tekniskNavn === tekniskNavn)

	const velgTekniskNavn = (grunnlagPath: string, tekniskNavn: string) => {
		formMethods.setValue(`${grunnlagPath}.kategori`, finnRegel(tekniskNavn)?.kategori ?? '')
		formMethods.setValue(`${grunnlagPath}.spesifisering`, [])
	}

	return (
		<FormDollyFieldArray
			name={path}
			header={header}
			newEntry={getInitialGrunnlag()}
			canBeEmpty={true}
			nested
		>
			{(grunnlagPath: string, idx: number) => {
				const regel = finnRegel(formMethods.watch(`${grunnlagPath}.tekniskNavn`))
				const gyldigeSpesifikasjonstyper = getStoettedeSpesifikasjonstyper(regel)
				const kategoriOptions = regel
					? [
							{
								value: regel.kategori,
								label: getKategoriLabel(kategoriKodeverkVerdier, regel.kategori),
							},
						]
					: []

				return (
					<div className="flexbox--flex-wrap sigrun-form" key={idx}>
						<FormSelect
							name={`${grunnlagPath}.tekniskNavn`}
							size="xxxlarge"
							label="Teknisk navn"
							options={tekniskNavnOptions}
							isLoading={veiledningLoading}
							isClearable={false}
							afterChange={(selected: Option | null) =>
								velgTekniskNavn(grunnlagPath, selected?.value ?? '')
							}
						/>
						<FormSelect
							name={`${grunnlagPath}.kategori`}
							size={'large'}
							label="Kategori"
							options={kategoriOptions}
							isDisabled={true}
							isClearable={false}
						/>
						<FormTextInput
							name={`${grunnlagPath}.andelOverfoertFraBarn`}
							label="Andel overført fra barn"
							type={'number'}
						/>
						<FormTextInput name={`${grunnlagPath}.beloep`} label="Beløp" type={'number'} />

						{gyldigeSpesifikasjonstyper.length > 0 && (
							<SpesifiseringArrayForm
								path={`${grunnlagPath}.spesifisering`}
								gyldigeTyper={gyldigeSpesifikasjonstyper}
							/>
						)}
					</div>
				)
			}}
		</FormDollyFieldArray>
	)
}
