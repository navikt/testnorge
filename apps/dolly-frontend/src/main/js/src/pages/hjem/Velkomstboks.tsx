import { useEffect, useState } from 'react'
import styled from 'styled-components'
import { BodyLong, Box, Heading, HGrid, Link, VStack } from '@navikt/ds-react'
import { ExternalLinkIcon } from '@navikt/aksel-icons'
// @ts-ignore
import Bakgrunn from '@/components/ui/background/backgrounds/DefaultSimple.svg'
import Navigering from '@/pages/gruppeOversikt/Navigering'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { getFornavn, getHilsen } from '@/pages/hjem/hilsen'

const DOKUMENTASJON_URL = 'https://navikt.github.io/testnorge/testnav/latest/index.html#dolly'
const ETT_MINUTT = 60_000

const bakgrunnStil = {
	backgroundImage: `url(${Bakgrunn})`,
	backgroundSize: '100% auto',
	backgroundPosition: 'center bottom',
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
		width: fit-content;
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

	return (
		<Box
			as="section"
			aria-labelledby="velkomst-tittel"
			borderRadius="12"
			padding={{ xs: 'space-20', md: 'space-40' }}
			style={bakgrunnStil}
		>
			<VStack gap="space-20">
				<EnLinjesTittel level="1" size="xlarge" id="velkomst-tittel">
					{hilsen}
				</EnLinjesTittel>
				<HGrid columns={{ xs: 1, md: '3fr 2fr' }}>
					<VStack gap="space-20">
						<BodyLong>
							Velkommen til Dolly! Trenger du hjelp til å komme i gang, kan du{' '}
							<Link href={DOKUMENTASJON_URL} target="_blank" rel="noopener noreferrer">
								lese mer her
								<ExternalLinkIcon title="Åpnes i ny fane" />
							</Link>{' '}
							Om du ønsker å gå direkte til en konkret person, bestilling eller gruppe, kan du bruke
							søkefeltet under.
						</BodyLong>
						<SoekWrapper>
							<Navigering />
						</SoekWrapper>
					</VStack>
				</HGrid>
			</VStack>
		</Box>
	)
}
