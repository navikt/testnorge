import React from 'react'
import styled from 'styled-components'

const StyledText = styled.span`
	display: block;
	overflow: hidden;
	white-space: nowrap;
	text-overflow: ellipsis;
`

interface TruncatedTextProps {
	text: string
}

export const TruncatedText = ({ text }: TruncatedTextProps) => {
	const settTittelHvisAvkortet = (event: React.MouseEvent<HTMLSpanElement>) => {
		const element = event.currentTarget
		element.title = element.scrollWidth > element.clientWidth ? text : ''
	}

	return <StyledText onMouseEnter={settTittelHvisAvkortet}>{text}</StyledText>
}

export const formatTruncatedOptionLabel = (option: { label: string }) => (
	<TruncatedText text={option.label} />
)
