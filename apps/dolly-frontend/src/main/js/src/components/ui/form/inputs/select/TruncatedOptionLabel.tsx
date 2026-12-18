import React from 'react'
import styled from 'styled-components'

const StyledLabel = styled.span`
	display: block;
	overflow: hidden;
	white-space: nowrap;
	text-overflow: ellipsis;
`

interface TruncatedOptionLabelProps {
	label: string
}

export const TruncatedOptionLabel = ({ label }: TruncatedOptionLabelProps) => {
	const settTittelHvisAvkortet = (event: React.MouseEvent<HTMLSpanElement>) => {
		const element = event.currentTarget
		element.title = element.scrollWidth > element.clientWidth ? label : ''
	}

	return <StyledLabel onMouseEnter={settTittelHvisAvkortet}>{label}</StyledLabel>
}

export const formatTruncatedOptionLabel = (option: { label: string }) => (
	<TruncatedOptionLabel label={option.label} />
)
