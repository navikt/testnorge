import styled from 'styled-components'
// @ts-ignore
import Default from '@/components/ui/background/backgrounds/Default.svg'
// @ts-ignore
import Christmas from '@/components/ui/background/backgrounds/Christmas.svg'
// @ts-ignore
import Winter from '@/components/ui/background/backgrounds/Winter.svg'
// @ts-ignore
import Halloween from '@/components/ui/background/backgrounds/Halloween.svg'
// @ts-ignore
import Fall from '@/components/ui/background/backgrounds/Fall.svg'
// @ts-ignore
import Spring from '@/components/ui/background/backgrounds/Spring.svg'
// @ts-ignore
import Paaske from '@/components/ui/background/backgrounds/Paaske.svg'
// @ts-ignore
import Sommer from '@/components/ui/background/backgrounds/Sommer.svg'
// @ts-ignore
import Faarikaal from '@/components/ui/background/backgrounds/Faarikaal.svg'

import '@/snow.scss'
import '@/rain.scss'
import '@/flowers.scss'
import { NEDBOER_TYPE, useWeatherFyrstikkAlleen } from '@/utils/hooks/useWeather'
import * as _ from 'lodash-es'
import {
	getSesong,
	getSesongBakgrunnsfarge,
	isChristmas,
	isEaster,
	Sesong,
} from '@/components/ui/background/sesong'

const bakgrunnsbilder: Record<Sesong, string> = {
	paaske: Paaske,
	vaar: Spring,
	sommer: Sommer,
	halloween: Halloween,
	faarikaal: Faarikaal,
	hoest: Fall,
	vinter: Winter,
	jul: Christmas,
	standard: Default,
}

const DefaultBackground = styled.div`
	background-image: url(${() => bakgrunnsbilder[getSesong()]});
	background-size: 100%;
	overflow: hidden;
	background-repeat: no-repeat;
	background-position: center bottom;
	background-color: ${() => getSesongBakgrunnsfarge()};
`

const animateNedboer = (millimeterNedboer: number, nedBoerType: NEDBOER_TYPE) => {
	const month = new Date().getMonth()
	if (month >= 2 && month <= 4) {
		return (
			<>
				{Array.from(Array(50).keys()).map((idx) => (
					<div key={idx} className="flower" />
				))}
			</>
		)
	} else if (nedBoerType === NEDBOER_TYPE.SNOW) {
		return (
			<>
				{Array.from(Array(70).keys()).map((idx) => (
					<div key={idx} className="snowflake" />
				))}
			</>
		)
	} else {
		return (
			<>
				{Array.from(Array(3 * _.round(millimeterNedboer) * 10).keys()).map((idx) => (
					<div key={idx} className="rain" />
				))}
			</>
		)
	}
}

export const Background = (props: any) => {
	const { millimeterNedboer = 0, nedBoerType } = useWeatherFyrstikkAlleen()
	const nedboer = isChristmas
		? animateNedboer(millimeterNedboer, NEDBOER_TYPE.SNOW)
		: animateNedboer(millimeterNedboer, nedBoerType)
	return (
		<>
			{!isEaster && nedboer}
			<DefaultBackground>{props.children}</DefaultBackground>
		</>
	)
}
