import { Fragment } from 'react'
import { TitleValue } from '@/components/ui/titleValue/TitleValue'
import * as _ from 'lodash-es'
import { arrayToString, codeToNorskLabel, formatDate, oversettBoolean } from '@/utils/DataFormatter'

const UGRUPPERT = 'annet'

export type SoekMalPathGroups = Record<string, string[]>

const getPathToHeading = (pathGroups: SoekMalPathGroups): Record<string, string> =>
	Object.entries(pathGroups).reduce(
		(acc, [heading, paths]) => {
			paths.forEach((path) => {
				acc[path] = heading
			})
			return acc
		},
		{} as Record<string, string>,
	)

const labelUtenOverskrift = (path: string, heading: string) =>
	path.startsWith(`${heading}.`) ? path.slice(heading.length + 1) : path

const isObject = (value: unknown): value is Record<string, unknown> =>
	typeof value === 'object' && value !== null && !Array.isArray(value)

const isIsoDate = (value: string): boolean => /^\d{4}-\d{2}-\d{2}(T\d{2}:\d{2}:\d{2})?/.test(value)

const formatValue = (value: unknown): unknown => {
	if (typeof value === 'boolean') {
		return oversettBoolean(value)
	}
	if (Array.isArray(value)) {
		return arrayToString(value.map(formatValue))
	}
	if (typeof value === 'string') {
		if (isIsoDate(value)) {
			return formatDate(value)
		}
		return codeToNorskLabel(value)
	}
	return value
}

const flattenKriterier = (
	kriterier: unknown,
	parentTitle = '',
): { title: string; value: unknown }[] => {
	if (!isObject(kriterier)) {
		return [{ title: parentTitle, value: kriterier }]
	}
	return Object.entries(kriterier).flatMap(([key, value]) => {
		const title = parentTitle ? `${parentTitle}.${key}` : key
		if (isObject(value)) {
			return flattenKriterier(value, title)
		}
		return [{ title, value }]
	})
}

const groupKriterier = (
	soekKriterier: Record<string, unknown>,
	pathGroups: SoekMalPathGroups,
	getLabel: (path: string, heading: string) => string,
) => {
	const pathToHeading = getPathToHeading(pathGroups)
	const grupper = _.groupBy(
		flattenKriterier(soekKriterier),
		(entry) => pathToHeading[entry.title] ?? UGRUPPERT,
	)
	return _.uniq([...Object.keys(pathGroups), UGRUPPERT])
		.filter((heading) => grupper[heading]?.length)
		.map((heading) => ({
			heading,
			entries: grupper[heading].map((entry) => ({
				...entry,
				label: getLabel(entry.title, heading),
			})),
		}))
}

interface SoekMalVisningProps {
	soekKriterier: Record<string, unknown>
	pathGroups: SoekMalPathGroups
	getLabel?: (path: string, heading: string) => string
}

export const SoekMalVisning = ({
	soekKriterier,
	pathGroups,
	getLabel = labelUtenOverskrift,
}: SoekMalVisningProps) => {
	return (
		<div className="bestilling-visning">
			{groupKriterier(soekKriterier, pathGroups, getLabel).map(({ heading, entries }) => (
				<Fragment key={heading}>
					<h4 style={{ marginTop: 0 }}>{codeToNorskLabel(heading)}</h4>
					<div className="bestilling-blokk" style={{ marginBottom: '20px' }}>
						<div className="flexbox--flex-wrap">
							{entries.map(({ title, label, value }) => (
								<TitleValue
									key={title}
									title={codeToNorskLabel(label)}
									value={formatValue(value)}
								/>
							))}
						</div>
					</div>
				</Fragment>
			))}
		</div>
	)
}
