import React, { useState } from 'react'
import Loading from '@/components/ui/loading/Loading'
import { SearchField } from '@/components/searchField/SearchField'
import {
	useDollyOrganisasjonMalerBrukerOgMalnavn,
	useMalbestillingBruker,
} from '@/utils/hooks/useMaler'
import { HStack, InfoCard, Tabs, VStack } from '@navikt/ds-react'
import { MalPanel } from '@/pages/maler/MalPanel'
import { TestComponentSelectors } from '#/mocks/Selectors'
import {
	Buildings3Icon,
	InformationSquareFillIcon,
	MagnifyingGlassIcon,
	PersonGroupIcon,
} from '@navikt/aksel-icons'
import { useSearchHotkey } from '@/utils/hooks/useSearchHotkey'
import { useSoekMalerBruker } from '@/utils/hooks/useTemplateSearch'
import { SoekMalTyper } from '@/components/ui/soekMaler/soekMalTyper'

export enum MalType {
	PERSON = 'person',
	ORGANISASJON = 'organisasjon',
	TENORSOEK = 'tenorsoek',
	DOLLYSOEK = 'dollysoek',
}

export default ({ brukerId }: { brukerId?: string }) => {
	const [searchText, setSearchText] = useState('')
	const [underRedigering, setUnderRedigering] = useState([])
	const searchInputRef = React.useRef(null)
	const shortcutKey = useSearchHotkey(searchInputRef)

	const { maler: egneMaler, loading, mutate } = useMalbestillingBruker(brukerId)

	const {
		maler: egneOrgMaler,
		loading: orgLoading,
		mutate: orgMutate,
	} = useDollyOrganisasjonMalerBrukerOgMalnavn(brukerId)

	const {
		maler: egneTenorsoekMaler,
		loading: tenorsoekLoading,
		mutate: tenorsoekMutate,
	} = useSoekMalerBruker(SoekMalTyper.TENOR, brukerId)

	const {
		maler: egneDollysoekMaler,
		loading: dollysoekLoading,
		mutate: dollysoekMutate,
	} = useSoekMalerBruker(SoekMalTyper.DOLLY, brukerId)

	const isLoading = loading || orgLoading || tenorsoekLoading || dollysoekLoading
	const antallEgneMaler = egneMaler?.length
	const antallEgneOrgMaler = egneOrgMaler?.length
	const antallEgneTenorsoekMaler = egneTenorsoekMaler?.length
	const antallEgneDollysoekMaler = egneDollysoekMaler?.length

	const mutateAlle = () => {
		mutate()
		orgMutate()
		tenorsoekMutate()
		dollysoekMutate()
	}

	return (
		<VStack gap="space-16" className="maloversikt">
			<HStack
				justify="space-between"
				align="center"
				gap="space-16"
				wrap
				className="maloversikt__header"
			>
				<h1>Mine maler</h1>
				<SearchField
					placeholder={`Søk etter mal (${shortcutKey})`}
					setText={setSearchText}
					ref={searchInputRef}
					data-testid={TestComponentSelectors.INPUT_MALER_SOEK}
				/>
			</HStack>
			{isLoading ? (
				<Loading label="Loading" />
			) : antallEgneMaler === 0 &&
			  antallEgneOrgMaler === 0 &&
			  antallEgneTenorsoekMaler === 0 &&
			  antallEgneDollysoekMaler === 0 ? (
				<InfoCard data-color="info" style={{ marginBottom: '20px' }}>
					<InfoCard.Message icon={<InformationSquareFillIcon aria-hidden />}>
						Du har ingen maler enda. Neste gang du oppretter en ny person kan du lagre bestillingen
						som en mal på siste side av bestillingsveilederen.
					</InfoCard.Message>
				</InfoCard>
			) : (
				<Tabs defaultValue={MalType.PERSON}>
					<Tabs.List>
						<Tabs.Tab
							data-testid={TestComponentSelectors.TOGGLE_MALER_PERSONER}
							value={MalType.PERSON}
							label={'Personer'}
							icon={<PersonGroupIcon aria-hidden />}
						/>
						<Tabs.Tab
							data-testid={TestComponentSelectors.TOGGLE_MALER_ORGANISASJONER}
							value={MalType.ORGANISASJON}
							label={'Organisasjoner'}
							icon={<Buildings3Icon aria-hidden />}
						/>
						<Tabs.Tab
							value={MalType.TENORSOEK}
							label={'Tenor-søk'}
							icon={<MagnifyingGlassIcon aria-hidden />}
						/>
						<Tabs.Tab
							data-testid={TestComponentSelectors.TOGGLE_MALER_DOLLYSOEK}
							value={MalType.DOLLYSOEK}
							label={'Dolly-søk'}
							icon={<MagnifyingGlassIcon aria-hidden />}
						/>
					</Tabs.List>
					<Tabs.Panel value={MalType.PERSON}>
						<MalPanel
							antallEgneMaler={antallEgneMaler}
							malListe={egneMaler}
							searchText={searchText}
							type={MalType.PERSON}
							mutate={mutateAlle}
							underRedigering={underRedigering}
							setUnderRedigering={setUnderRedigering}
						/>
					</Tabs.Panel>
					<Tabs.Panel value={MalType.ORGANISASJON}>
						<MalPanel
							antallEgneMaler={antallEgneOrgMaler}
							malListe={egneOrgMaler}
							searchText={searchText}
							type={MalType.ORGANISASJON}
							mutate={mutateAlle}
							underRedigering={underRedigering}
							setUnderRedigering={setUnderRedigering}
						/>
					</Tabs.Panel>
					<Tabs.Panel value={MalType.TENORSOEK}>
						<MalPanel
							antallEgneMaler={antallEgneTenorsoekMaler}
							malListe={egneTenorsoekMaler}
							searchText={searchText}
							type={MalType.TENORSOEK}
							mutate={mutateAlle}
							underRedigering={underRedigering}
							setUnderRedigering={setUnderRedigering}
						/>
					</Tabs.Panel>
					<Tabs.Panel value={MalType.DOLLYSOEK}>
						<MalPanel
							antallEgneMaler={antallEgneDollysoekMaler}
							malListe={egneDollysoekMaler}
							searchText={searchText}
							type={MalType.DOLLYSOEK}
							mutate={mutateAlle}
							underRedigering={underRedigering}
							setUnderRedigering={setUnderRedigering}
						/>
					</Tabs.Panel>
				</Tabs>
			)}
		</VStack>
	)
}
