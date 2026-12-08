import React from 'react'
import { ErrorBoundary } from '@/components/ui/appError/ErrorBoundary'
import { Box, Button, InfoCard, Table } from '@navikt/ds-react'
import { Mal } from '@/utils/hooks/useMaler'
import { EndreMalnavn } from './EndreMalnavn'
import { TestComponentSelectors } from '#/mocks/Selectors'
import {
	ExclamationmarkTriangleFillIcon,
	InformationSquareFillIcon,
	PencilWritingIcon,
} from '@navikt/aksel-icons'
import { SlettMal } from '@/pages/maler/SlettMal'
import { initialValuesBasedOnMal } from '@/components/bestillingsveileder/options/malOptions'
import { useDollyEnvironments } from '@/utils/hooks/useEnvironments'
import * as _ from 'lodash-es'
import { Bestillingsdata } from '@/components/bestilling/sammendrag/bestillingsdata/Bestillingsdata'
import { isEmpty } from '@/components/fagsystem/pdlf/form/partials/utils'
import { BestillingsdataOrganisasjon } from '@/components/bestilling/sammendrag/bestillingsdata/BestillingsdataOrganisasjon'
import { MalType } from '@/pages/maler/Maloversikt'
import { SoekMalVisning } from '@/components/ui/soekMaler/SoekMalVisning'
import { getSoekMalConfig } from '@/pages/maler/soekMalConfig'

type Props = {
	antallEgneMaler: any
	malListe: any
	searchText: string
	type: string
	mutate: () => void
	underRedigering: any
	setUnderRedigering: any
}

type MalVisningProps = {
	bestillingData: any
	bestillingBasedOnMal: any
	soekKriterier: Record<string, unknown>
}

export const MalPanel = ({
	antallEgneMaler,
	malListe,
	searchText,
	type,
	mutate,
	underRedigering,
	setUnderRedigering,
}: Props) => {
	const { dollyEnvironments } = useDollyEnvironments()

	const erUnderRedigering = (id: number) => underRedigering.includes(id)

	const avsluttRedigering = (id: number) => {
		setUnderRedigering((erUnderRedigering: any[]) =>
			erUnderRedigering.filter((number) => number !== id),
		)
	}

	const harUtdaterteVerdier = (bestilling: any) => {
		if (bestilling?.aareg?.find((arbforh: any) => arbforh?.amelding?.length > 0)) {
			return 'Denne malen er utdatert, og vil ikke fungere som den skal. Dette fordi den inneholder arbeidsforhold med A-melding, som ikke lenger er støttet. Vi anbefaler at du sletter denne malen og oppretter en ny.'
		}
		if (
			_.has(bestilling, 'sykemelding.syntSykemelding') ||
			_.has(bestilling, 'sykemelding.detaljertSykemelding')
		) {
			return 'Denne malen er utdatert, og vil ikke fungere som den skal. Dette fordi den inneholder en sykemelding-type som ikke lenger er støttet. Vi anbefaler at du sletter denne malen og oppretter en ny.'
		}
		if (_.has(bestilling, 'sigrunstub')) {
			return 'Denne malen er utdatert, og vil ikke fungere som den skal. Dette fordi den inneholder sigrunstub med lignet inntekt, som ikke lenger er støttet. Vi anbefaler at du sletter denne malen og oppretter en ny.'
		}
		if (_.has(bestilling, 'inntektstub')) {
			return 'Denne malen er utdatert, og vil ikke fungere som den skal. Dette fordi den inneholder Inntektstub-data på et gammelt format, som ikke lenger er støttet. Vi anbefaler at du sletter denne malen og oppretter en ny.'
		}
	}

	const maler = malerFiltrert(malListe, searchText)

	const DataCells = ({ id, malNavn }: { id: number; malNavn: string }) => (
		<>
			<Table.DataCell scope="row" width={'75%'}>
				{erUnderRedigering(id) ? (
					<EndreMalnavn
						malNavn={malNavn}
						id={id}
						type={type}
						avsluttRedigering={(id: number) => {
							avsluttRedigering(id)
							mutate()
						}}
					/>
				) : (
					<span style={{ fontWeight: 'normal' }}>{malNavn}</span>
				)}
			</Table.DataCell>
			<Table.DataCell align={'center'} width={'15%'}>
				{erUnderRedigering(id) ? (
					<Button variant={'secondary'} size={'small'} onClick={() => avsluttRedigering(id)}>
						Avbryt
					</Button>
				) : (
					<Button
						data-testid={TestComponentSelectors.BUTTON_MALER_ENDRE_MALNAVN}
						onClick={() => {
							setUnderRedigering(underRedigering.concat([id]))
						}}
						variant={'tertiary'}
						icon={<PencilWritingIcon title="Endre navn" />}
						size={'small'}
					/>
				)}
			</Table.DataCell>
			<Table.DataCell width={'10%'}>
				<SlettMal id={id} type={type} mutate={mutate} />
			</Table.DataCell>
		</>
	)

	const soekMalConfig = getSoekMalConfig(type)

	const MalVisning = ({ bestillingData, bestillingBasedOnMal, soekKriterier }: MalVisningProps) => {
		if (soekMalConfig) {
			return (
				<SoekMalVisning
					soekKriterier={soekKriterier}
					pathGroups={soekMalConfig.pathGroups}
					getLabel={soekMalConfig.getLabel}
				/>
			)
		}
		switch (type) {
			case MalType.ORGANISASJON:
				return <BestillingsdataOrganisasjon bestilling={bestillingData.organisasjon} />
			case MalType.PERSON:
				return <Bestillingsdata bestilling={bestillingBasedOnMal} />
			default:
				return null
		}
	}

	return (
		<Box background="default" padding="space-16">
			{antallEgneMaler > 0 ? (
				malerFiltrert(malListe, searchText).length > 0 ? (
					<ErrorBoundary>
						<Table>
							<Table.Header>
								<Table.Row>
									<Table.HeaderCell />
									<Table.HeaderCell scope="col">Malnavn</Table.HeaderCell>
									<Table.HeaderCell scope="col" align={'center'}>
										Endre navn
									</Table.HeaderCell>
									<Table.HeaderCell scope="col">Slett</Table.HeaderCell>
								</Table.Row>
							</Table.Header>
							<Table.Body>
								{maler.map(({ malNavn, id, malBestilling, bestilling, soekKriterier }) => {
									const bestillingData = malBestilling || bestilling || soekKriterier

									const alert = soekMalConfig ? null : harUtdaterteVerdier(bestillingData)
									const erTomBestilling = soekMalConfig
										? Object.keys(soekKriterier ?? {}).length === 0
										: isEmpty(bestillingData, ['id2032', 'identtype', 'syntetisk'])
									const bestillingBasedOnMal = soekMalConfig
										? null
										: initialValuesBasedOnMal(
												{
													bestilling: bestillingData,
												},
												dollyEnvironments,
											)
									return (
										<Table.ExpandableRow
											key={id}
											content={
												<>
													{alert && (
														<InfoCard
															data-color="warning"
															size={'small'}
															style={{ marginBottom: '20px' }}
														>
															<InfoCard.Message
																icon={<ExclamationmarkTriangleFillIcon aria-hidden />}
															>
																{alert}
															</InfoCard.Message>
														</InfoCard>
													)}
													{erTomBestilling && (
														<InfoCard
															data-color="info"
															size={'small'}
															style={{ marginBottom: '20px' }}
														>
															<InfoCard.Message icon={<InformationSquareFillIcon aria-hidden />}>
																{soekMalConfig
																	? 'Denne malen inneholder ingen søkekriterier.'
																	: 'Denne malen inneholder ingen bestillingsdata.'}
															</InfoCard.Message>
														</InfoCard>
													)}
													<div className="bestilling-data">
														<MalVisning
															bestillingData={bestillingData}
															bestillingBasedOnMal={bestillingBasedOnMal}
															soekKriterier={soekKriterier}
														/>
													</div>
												</>
											}
										>
											<DataCells id={id} malNavn={malNavn} />
										</Table.ExpandableRow>
									)
								})}
							</Table.Body>
						</Table>
					</ErrorBoundary>
				) : (
					<InfoCard data-color="info" style={{ marginBottom: '20px' }}>
						<InfoCard.Message icon={<InformationSquareFillIcon aria-hidden />}>
							Ingen maler samsvarte med søket ditt
						</InfoCard.Message>
					</InfoCard>
				)
			) : (
				<InfoCard data-color="info" style={{ marginBottom: '20px' }}>
					<InfoCard.Message icon={<InformationSquareFillIcon aria-hidden />}>
						{soekMalConfig
							? `Du har ingen maler for ${soekMalConfig.navn} enda. Neste gang du gjør et nytt ${soekMalConfig.navn} kan du lagre søket som en mal.`
							: `Du har ingen maler for ${type} enda. Neste gang du oppretter en ny ${type} kan du lagre bestillingen
						som en mal på siste side av bestillingsveilederen.`}
					</InfoCard.Message>
				</InfoCard>
			)}
		</Box>
	)
}

const malerFiltrert = (malListe: Mal[], searchText: string) =>
	malListe?.filter?.((mal) => mal.malNavn?.toLowerCase().includes(searchText.toLowerCase()))
