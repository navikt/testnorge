import { HGrid, LinkCard } from '@navikt/ds-react'
import { BookIcon, LightBulbIcon, QuestionmarkCircleIcon } from '@navikt/aksel-icons'

const DOKUMENTASJON_URL = 'https://navikt.github.io/testnorge/testnav/latest/index.html'

const DOKUMENTASJON_LENKER = [
	{
		tittel: 'Retningslinjer',
		href: `${DOKUMENTASJON_URL}#dolly_retningslinjer`,
		ikon: BookIcon,
	},
	{
		tittel: 'Brukerveiledning',
		href: `${DOKUMENTASJON_URL}#brukerveiledning`,
		ikon: LightBulbIcon,
	},
	{
		tittel: 'Ofte stilte spørsmål',
		href: `${DOKUMENTASJON_URL}#faq`,
		ikon: QuestionmarkCircleIcon,
	},
]

export const DokumentasjonLenker = () => (
	<HGrid columns={{ xs: 1, md: 3 }} gap="space-16">
		{DOKUMENTASJON_LENKER.map(({ tittel, href, ikon: Ikon }) => (
			<LinkCard key={tittel}>
				<LinkCard.Icon>
					<Ikon aria-hidden fontSize="2rem" />
				</LinkCard.Icon>
				<LinkCard.Title>
					<LinkCard.Anchor href={href} target="_blank" rel="noopener noreferrer">
						{tittel}
					</LinkCard.Anchor>
				</LinkCard.Title>
			</LinkCard>
		))}
	</HGrid>
)
