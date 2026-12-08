import { CSSProperties, useLayoutEffect, useRef, useState } from 'react'
import styled from 'styled-components'
import { HGrid, VStack } from '@navikt/ds-react'
import { Velkomstboks } from '@/pages/hjem/Velkomstboks'
import {
	DokumentasjonKort,
	DokumentasjonLenke,
	NyhetBoks,
	SoekEtterPersonerBoks,
} from '@/pages/hjem/HjemPlassholdere'
import { MinePersonerBoks } from '@/pages/hjem/MinePersonerBoks'
import { StatistikkBoks } from '@/pages/hjem/StatistikkBoks'

const SIDE_PADDING = '20px'
const MAKS_BREDDE = '1800px'

const HjemPageKlassisk = () => {
	return (
		<VStack gap="space-24" style={{ marginBottom: 'var(--ax-space-24)' }}>
			<Velkomstboks />
			<DokumentasjonKort />
			<NyhetBoks />
			<HGrid columns={{ xs: 1, lg: '3fr 2fr' }} gap="space-24">
				<MinePersonerBoks />
				<SoekEtterPersonerBoks />
			</HGrid>
			<StatistikkBoks />
			{/*<DokumentasjonLenke />*/}
		</VStack>
	)
}

const ResponsivGrid = styled.div`
	display: grid;
	gap: var(--ax-space-24);
	width: min(100vw - 2 * ${SIDE_PADDING}, ${MAKS_BREDDE});
	margin-left: calc(50% - min(50vw - ${SIDE_PADDING}, ${MAKS_BREDDE} / 2));
	margin-bottom: var(--ax-space-24);
	grid-template-columns: minmax(0, 1fr);
	grid-template-areas:
		'velkomst'
		'dokumentasjon'
		'nyhet'
		'personer'
		'soek'
		'statistikk';

	@media (min-width: 768px) {
		grid-template-columns: repeat(2, minmax(0, 1fr));
		grid-template-areas:
			'velkomst velkomst'
			'dokumentasjon dokumentasjon'
			'nyhet nyhet'
			'personer soek'
			'statistikk statistikk';
	}

	@media (min-width: 1024px) and (min-height: 640px) {
		height: calc(100dvh - var(--hjem-topp, 0px) - ${SIDE_PADDING});
		margin-bottom: 0;
		grid-template-columns: minmax(0, 5fr) minmax(0, 4fr) minmax(0, 6fr);
		grid-template-rows: auto auto minmax(0, 1fr);
		grid-template-areas:
			'velkomst velkomst nyhet'
			'dokumentasjon dokumentasjon dokumentasjon'
			'personer soek statistikk';
	}
`

const Celle = styled.div<{ $omraade: string; $scroll?: boolean }>`
	grid-area: ${({ $omraade }) => $omraade};
	min-width: 0;
	min-height: 0;
	overflow: ${({ $scroll }) => ($scroll ? 'auto' : 'visible')};

	& > * {
		min-height: 100%;
	}
`

const useAvstandTilTopp = () => {
	const ref = useRef<HTMLDivElement>(null)
	const [avstand, setAvstand] = useState(0)

	useLayoutEffect(() => {
		const maal = () => {
			if (!ref.current) return
			setAvstand(ref.current.getBoundingClientRect().top + window.scrollY)
		}
		maal()
		window.addEventListener('resize', maal)
		return () => window.removeEventListener('resize', maal)
	}, [])

	return { ref, avstand }
}

const HjemPageResponsiv = () => {
	const { ref, avstand } = useAvstandTilTopp()

	return (
		<ResponsivGrid ref={ref} style={{ '--hjem-topp': `${avstand}px` } as CSSProperties}>
			<Celle $omraade="velkomst">
				<Velkomstboks />
			</Celle>
			<Celle $omraade="dokumentasjon">
				<DokumentasjonKort />
			</Celle>
			<Celle $omraade="nyhet">
				<NyhetBoks />
			</Celle>
			<Celle $omraade="personer" $scroll>
				<MinePersonerBoks />
			</Celle>
			<Celle $omraade="soek" $scroll>
				<SoekEtterPersonerBoks />
			</Celle>
			<Celle $omraade="statistikk" $scroll>
				<StatistikkBoks />
			</Celle>
		</ResponsivGrid>
	)
}

export default () => {
	return <HjemPageKlassisk />
	// return <HjemPageResponsiv />
}
