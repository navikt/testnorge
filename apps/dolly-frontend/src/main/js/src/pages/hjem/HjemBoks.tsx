import { ReactNode, useId } from 'react'
import { Box, Heading, HStack, VStack } from '@navikt/ds-react'

interface HjemBoksProps {
	tittel: string
	ikon: ReactNode
	children?: ReactNode
	handlinger?: ReactNode
}

export const HjemBoks = ({ tittel, ikon, children, handlinger }: HjemBoksProps) => {
	const tittelId = useId()

	return (
		<Box
			as="section"
			aria-labelledby={tittelId}
			background="default"
			padding="space-20"
			borderRadius="8"
			borderWidth="1"
			borderColor="neutral-subtle"
			minWidth="0"
		>
			<VStack gap="space-16" height="100%">
				<HStack gap="space-8" align="center" wrap={false}>
					{ikon}
					<Heading level="2" size="small" id={tittelId}>
						{tittel}
					</Heading>
				</HStack>
				{children}
				{handlinger && (
					<HStack gap="space-8" marginBlock="auto space-0" paddingBlock="space-8 space-0">
						{handlinger}
					</HStack>
				)}
			</VStack>
		</Box>
	)
}
