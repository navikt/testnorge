import { useEffect, useState } from 'react'
import styled from 'styled-components'
import { BodyLong, Box, Heading, HGrid, Link, Theme, VStack } from '@navikt/ds-react'
import { ExternalLinkIcon } from '@navikt/aksel-icons'
// @ts-ignore
import DefaultSimple from '@/components/ui/background/backgrounds/DefaultSimple.svg'
// @ts-ignore
import ChristmasSimple from '@/components/ui/background/backgrounds/ChristmasSimple.svg'
// @ts-ignore
import WinterSimple from '@/components/ui/background/backgrounds/WinterSimple.svg'
// @ts-ignore
import HalloweenSimple from '@/components/ui/background/backgrounds/HalloweenSimple.svg'
// @ts-ignore
import FallSimple from '@/components/ui/background/backgrounds/FallSimple.svg'
// @ts-ignore
import SpringSimple from '@/components/ui/background/backgrounds/SpringSimple.svg'
// @ts-ignore
import PaaskeSimple from '@/components/ui/background/backgrounds/PaaskeSimple.svg'
// @ts-ignore
import SommerSimple from '@/components/ui/background/backgrounds/SommerSimple.svg'
// @ts-ignore
import FaarikaalSimple from '@/components/ui/background/backgrounds/FaarikaalSimple.svg'
import {
	getSesong,
	getSesongBakgrunnsfarge,
	harMoerkBakgrunn,
	Sesong,
} from '@/components/ui/background/sesong'
import Navigering from '@/pages/gruppeOversikt/Navigering'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { getFornavn, getHilsen } from '@/pages/hjem/hilsen'

const DOKUMENTASJON_URL = 'https://navikt.github.io/testnorge/testnav/latest/index.html#dolly'
const ETT_MINUTT = 60_000

const enkleBakgrunnsbilder: Record<Sesong, string> = {
	paaske: PaaskeSimple,
	vaar: SpringSimple,
	sommer: SommerSimple,
	halloween: HalloweenSimple,
	faarikaal: FaarikaalSimple,
	hoest: FallSimple,
	vinter: WinterSimple,
	jul: ChristmasSimple,
	standard: DefaultSimple,
}

const bakgrunnStil = {
	backgroundImage: `url(${enkleBakgrunnsbilder[getSesong()]})`,
	backgroundColor: getSesongBakgrunnsfarge(),
	backgroundSize: 'auto 100%',
	backgroundPosition: 'right center',
	backgroundRepeat: 'no-repeat',
	containerType: 'inline-size',
}

const EnLinjesTittel = styled(Heading)`
	&& {
		margin: 0;
		font-size: clamp(1.25rem, 5cqi, 2.5rem);
	}
	white-space: nowrap;
	overflow: hidden;
	text-overflow: ellipsis;
	line-height: 1.2;
`

const SoekWrapper = styled.div`
	.finnperson-container.skjemaelement {
		width: 100%;
		max-width: 482px;

		> div {
			width: 100%;
			min-width: 0;
		}
	}

	.person-search__control {
		min-width: 0;
	}

	.navigering-feilmelding {
		margin-left: 0;
	}
`

const useNaavaerendeTidspunkt = () => {
	const [tidspunkt, setTidspunkt] = useState(() => new Date())

	useEffect(() => {
		const intervall = setInterval(() => setTidspunkt(new Date()), ETT_MINUTT)
		return () => clearInterval(intervall)
	}, [])

	return tidspunkt
}

export const Velkomstboks = () => {
	const { currentBruker } = useCurrentBruker()
	const tidspunkt = useNaavaerendeTidspunkt()
	const fornavn = getFornavn(currentBruker?.brukernavn)
	const hilsen = fornavn ? `${getHilsen(tidspunkt)}, ${fornavn}` : getHilsen(tidspunkt)
	const tekstTema = harMoerkBakgrunn() ? 'dark' : 'light'

	return (
		<Box
			as="section"
			aria-labelledby="velkomst-tittel"
			borderRadius="12"
			padding={{ xs: 'space-20', md: 'space-40' }}
			style={bakgrunnStil}
		>
			<VStack gap="space-20">
				<Theme asChild theme={tekstTema} hasBackground={false}>
					<EnLinjesTittel level="1" size="xlarge" id="velkomst-tittel">
						{hilsen}
					</EnLinjesTittel>
				</Theme>
				<HGrid columns={{ xs: 1, md: '3fr 2fr' }}>
					<VStack gap="space-20">
						<Theme asChild theme={tekstTema} hasBackground={false}>
							<BodyLong>
								Velkommen til Dolly! Trenger du hjelp til å komme i gang, kan du{' '}
								<Link href={DOKUMENTASJON_URL} target="_blank" rel="noopener noreferrer">
									lese mer her
									<ExternalLinkIcon title="Åpnes i ny fane" />
								</Link>{' '}
								Om du ønsker å gå direkte til en konkret person, bestilling eller gruppe, kan du
								bruke søkefeltet under.
							</BodyLong>
						</Theme>
						<SoekWrapper>
							<Navigering />
						</SoekWrapper>
					</VStack>
				</HGrid>
			</VStack>
		</Box>
	)
}
