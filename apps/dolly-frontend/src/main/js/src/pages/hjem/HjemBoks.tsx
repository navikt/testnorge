import { ReactNode, useId } from 'react'
import { Box, BoxProps, Heading, HStack, VStack } from '@navikt/ds-react'

export const HJEM_IKON_STOERRELSE = '2.5rem'

interface HjemBoksProps {
	tittel: string
	ikon: ReactNode
	children?: ReactNode
	handlinger?: ReactNode
	handlingerAlign?: 'start' | 'end'
	background?: BoxProps['background']
	borderColor?: BoxProps['borderColor']
}

export const HjemBoks = ({
	tittel,
	ikon,
	children,
	handlinger,
	handlingerAlign = 'start',
	background = 'default',
	borderColor = 'neutral-subtle',
}: HjemBoksProps) => {
	const tittelId = useId()

	return (
		<Box
			as="section"
			aria-labelledby={tittelId}
			background={background}
			padding="space-20"
			borderRadius="8"
			borderWidth="1"
			borderColor={borderColor}
			minWidth="0"
		>
			<VStack gap="space-16" height="100%">
				<HStack gap="space-16" align="center" wrap={false}>
					{ikon}
					<Heading level="2" size="medium" id={tittelId}>
						{tittel}
					</Heading>
				</HStack>
				{children}
				{handlinger && (
					<HStack
						gap="space-8"
						justify={handlingerAlign}
						marginBlock="auto space-0"
						paddingBlock="space-8 space-0"
					>
						{handlinger}
					</HStack>
				)}
			</VStack>
		</Box>
	)
}
