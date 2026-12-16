import React from 'react'
import { ActionMenu } from '@navikt/ds-react'
import { preloadComponentOnRoute } from '@/allRoutes'
import { matchPath, useLocation, useNavigate } from 'react-router'
import { ActionMenuWrapper, DropdownStyledLink } from './ActionMenuWrapper'
import Icon from '@/components/ui/icon/Icon'
import { TestComponentSelectors } from '#/mocks/Selectors'
import { PreloadableActionMenuItem } from '@/utils/PreloadableActionMenuItem'
import { dollySoekLocalStorageKey } from '@/pages/dollySoek/SoekForm'
import {
	tenorSoekLocalStorageKey,
	tenorSoekStateLocalStorageKey,
} from '@/pages/tenorSoek/constants'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { Gruppe, useEgneGrupper, useGruppeById } from '@/utils/hooks/useGruppe'

const activePaths = ['/gruppe', '/dollysoek', '/nyansettelser', '/tenorpersoner', '/identvalidator']

export const PersonDropdown = () => {
	const { pathname } = useLocation()
	const navigate = useNavigate()
	const { currentBruker } = useCurrentBruker()

	const isActive = activePaths.includes(pathname)
	const notBankidUser = currentBruker?.brukertype !== 'BANKID'
	const kanOpprettePersoner = Boolean(currentBruker) && notBankidUser
	const gruppeId = matchPath({ path: '/gruppe/:gruppeId', end: false }, pathname)?.params.gruppeId
	const aktivBrukerId = currentBruker?.representererTeam?.brukerId ?? currentBruker?.brukerId
	const aktivGruppe = useGruppeById(kanOpprettePersoner && gruppeId ? gruppeId : '')
	const egneGrupper = useEgneGrupper(kanOpprettePersoner ? aktivBrukerId : undefined)
	const nyesteAapneGruppe = egneGrupper.grupper?.contents
		.filter((kandidat) => !kandidat.erLaast)
		.reduce<Gruppe | undefined>(
			(nyeste, kandidat) => (!nyeste || kandidat.id > nyeste.id ? kandidat : nyeste),
			undefined,
		)
	const gruppe =
		aktivGruppe.gruppe && !aktivGruppe.gruppe.erLaast ? aktivGruppe.gruppe : nyesteAapneGruppe
	
	const harIngenGrupper =
		!gruppeId &&
		!egneGrupper.loading &&
		!egneGrupper.error &&
		egneGrupper.grupper?.contents.length === 0
	const bestillingsrute = gruppe ? `/gruppe/${gruppe.id}/bestilling` : '/bestilling'

	return (
		<ActionMenuWrapper
			title="Personer"
			isActive={isActive}
			dataTestId={TestComponentSelectors.BUTTON_HEADER_FINNPERSON}
		>
			<>
				<PreloadableActionMenuItem
					route="/gruppe"
					dataTestId={TestComponentSelectors.BUTTON_HEADER_PERSONER}
					style={{ color: '#212529' }}
				>
					<Icon kind="person" fontSize="1.5rem" />
					<DropdownStyledLink href="/gruppe">Mine personer</DropdownStyledLink>
				</PreloadableActionMenuItem>
				{kanOpprettePersoner && (
					<ActionMenu.Item
						disabled={harIngenGrupper}
						onClick={(event: React.MouseEvent) => {
							event.preventDefault()
							if (!harIngenGrupper) navigate(bestillingsrute)
						}}
						onMouseOver={() => preloadComponentOnRoute('/gruppe/:gruppeId/bestilling')}
						style={{ color: '#212529' }}
					>
						<Icon kind="person-plus" fontSize="1.5rem" />
						<DropdownStyledLink href={harIngenGrupper ? undefined : bestillingsrute}>
							Opprett personer{harIngenGrupper ? ' (ingen grupper ennå)' : ''}
						</DropdownStyledLink>
					</ActionMenu.Item>
				)}
				<PreloadableActionMenuItem
					route="/dollysoek"
					dataTestId={TestComponentSelectors.BUTTON_HEADER_DOLLYSOEK}
					style={{ color: '#212529' }}
				>
					<Icon kind="search" fontSize="1.5rem" />
					<DropdownStyledLink
						onClick={() => localStorage.removeItem(dollySoekLocalStorageKey)}
						href="/dollysoek"
					>
						Søk i Dolly
					</DropdownStyledLink>
				</PreloadableActionMenuItem>
				<PreloadableActionMenuItem
					route="/tenorpersoner"
					dataTestId={TestComponentSelectors.BUTTON_HEADER_TENOR}
					style={{ color: '#212529' }}
				>
					<Icon kind="search" fontSize="1.5rem" />
					<DropdownStyledLink
						onClick={() => {
							localStorage.removeItem(tenorSoekLocalStorageKey)
							localStorage.removeItem(tenorSoekStateLocalStorageKey)
						}}
						href="/tenorpersoner"
					>
						Søk i Tenor (Test-Norge)
					</DropdownStyledLink>
				</PreloadableActionMenuItem>
				{notBankidUser && (
					<PreloadableActionMenuItem route="/identvalidator" style={{ color: '#212529' }}>
						<Icon kind="arena" fontSize="1.5rem" />
						<DropdownStyledLink href="/identvalidator">Valider identer</DropdownStyledLink>
					</PreloadableActionMenuItem>
				)}
				<PreloadableActionMenuItem route="/nyansettelser" style={{ color: '#212529' }}>
					<Icon kind="briefcase" fontSize="1.5rem" />
					<DropdownStyledLink href="/nyansettelser">Vis nyansettelser</DropdownStyledLink>
				</PreloadableActionMenuItem>
			</>
		</ActionMenuWrapper>
	)
}
