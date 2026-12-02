import { FormSelect } from '@/components/ui/form/inputs/select/Select'
import { AdresseKodeverk, GtKodeverk } from '@/config/kodeverk'
import React, { SyntheticEvent } from 'react'
import { SelectOptionsManager as Options } from '@/service/SelectOptions'
import { FormCheckbox } from '@/components/ui/form/inputs/checbox/Checkbox'
import { FormTextInput } from '@/components/ui/form/inputs/textInput/TextInput'
import { SoekKategori } from '@/components/ui/soekForm/SoekFormWrapper'
import { adressePath } from '../SoekForm'
import { codeToNorskLabel } from '@/utils/DataFormatter'
import { Hjelpetekst } from '@/components/hjelpetekst/Hjelpetekst'

export const Adresser = ({ handleChange }: any) => {
	return (
		<SoekKategori>
			<div className="flexbox--full-width">
				<div className="flexbox--flex-wrap">
					<FormSelect
						name={`${adressePath}.kommunenummer`}
						kodeverk={AdresseKodeverk.Kommunenummer}
						size="large"
						placeholder="Velg kommunenummer ..."
						onChange={(val: SyntheticEvent) =>
							handleChange(val?.value || null, `${adressePath}.kommunenummer`)
						}
					/>
					<FormSelect
						name={`${adressePath}.postnummer`}
						kodeverk={AdresseKodeverk.Postnummer}
						size="large"
						placeholder="Velg postnummer ..."
						onChange={(val: SyntheticEvent) =>
							handleChange(val?.value || null, `${adressePath}.postnummer`)
						}
					/>
					<FormSelect
						name={`${adressePath}.bydelsnummer`}
						kodeverk={GtKodeverk.BYDEL}
						size="large"
						placeholder="Velg bydelsnummer ..."
						onChange={(val: SyntheticEvent) =>
							handleChange(val?.value || null, `${adressePath}.bydelsnummer`)
						}
					/>
					<FormSelect
						name={`${adressePath}.addressebeskyttelse`}
						options={Options('gradering')}
						size="xlarge"
						placeholder="Velg adressebeskyttelse (kode 6/7) ..."
						onChange={(val: SyntheticEvent) =>
							handleChange(val?.value || null, `${adressePath}.addressebeskyttelse`)
						}
					/>
				</div>
				<div className="flexbox--flex-wrap">
					<FormTextInput
						name={`${adressePath}.adressehistorikk.antallBostedsadresser`}
						placeholder="Antall bostedsadresser ..."
						type="number"
						onBlur={(val: SyntheticEvent) =>
							handleChange(
								val?.target?.value || null,
								`${adressePath}.adressehistorikk.antallBostedsadresser`,
							)
						}
					/>
					<FormTextInput
						name={`${adressePath}.adressehistorikk.antallKontaktadresser`}
						placeholder="Antall kontaktadresser ..."
						type="number"
						onBlur={(val: SyntheticEvent) =>
							handleChange(
								val?.target?.value || null,
								`${adressePath}.adressehistorikk.antallKontaktadresser`,
							)
						}
					/>
					<FormTextInput
						name={`${adressePath}.adressehistorikk.antallOppholdsadresser`}
						placeholder="Antall oppholdsadresser ..."
						type="number"
						onBlur={(val: SyntheticEvent) =>
							handleChange(
								val?.target?.value || null,
								`${adressePath}.adressehistorikk.antallOppholdsadresser`,
							)
						}
					/>
					<div style={{ marginLeft: '-20px', marginTop: '5px' }}>
						<Hjelpetekst>
							I disse tre feltene velges minimum antall historiske adresser (pluss gjeldende). Eks:
							"2" bostedsadresser gir treff på personer med tre eller flere adresser.
						</Hjelpetekst>
					</div>
				</div>
			</div>
			<FormCheckbox
				name={`${adressePath}.harBostedsadresse`}
				label="Har bostedsadresse"
				onChange={(val: SyntheticEvent) =>
					handleChange(val.target.checked, `${adressePath}.harBostedsadresse`)
				}
			/>
			<FormCheckbox
				name={`${adressePath}.harOppholdsadresse`}
				label="Har oppholdsadresse"
				onChange={(val: SyntheticEvent) =>
					handleChange(val.target.checked, `${adressePath}.harOppholdsadresse`)
				}
			/>
			<FormCheckbox
				name={`${adressePath}.harKontaktadresse`}
				label="Har kontaktadresse"
				onChange={(val: SyntheticEvent) =>
					handleChange(val.target.checked, `${adressePath}.harKontaktadresse`)
				}
			/>
			{/*//Soek paa matrikkeladresse fungerer for tiden ikke*/}
			{/*<FormCheckbox*/}
			{/*	name={`${adressePath}.harMatrikkelAdresse`}*/}
			{/*	label="Har matrikkeladresse"*/}
			{/*	onChange={(val: SyntheticEvent) =>*/}
			{/*		handleChangeAdresse(val.target.checked, 'harMatrikkelAdresse')*/}
			{/*	}*/}
			{/*/>*/}
			<FormCheckbox
				name={`${adressePath}.harUtenlandsadresse`}
				label="Har utenlandsadresse"
				onChange={(val: SyntheticEvent) =>
					handleChange(val.target.checked, `${adressePath}.harUtenlandsadresse`)
				}
			/>
			<FormCheckbox
				name={`${adressePath}.harUkjentAdresse`}
				label="Har ukjent adresse"
				onChange={(val: SyntheticEvent) =>
					handleChange(val.target.checked, `${adressePath}.harUkjentAdresse`)
				}
			/>
			<FormCheckbox
				name={`${adressePath}.harBydelsnummer`}
				label="Har bydelsnummer"
				onChange={(val: SyntheticEvent) =>
					handleChange(val.target.checked, `${adressePath}.harBydelsnummer`)
				}
			/>
		</SoekKategori>
	)
}
