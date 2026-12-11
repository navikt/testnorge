import { Link as RouterLink, useNavigate } from 'react-router'
import styled from 'styled-components'
import useSWR from 'swr'
import { BodyShort, Button, ErrorMessage, InfoCard, Skeleton, VStack } from '@navikt/ds-react'
import {
	ChevronRightIcon,
	InformationSquareIcon,
	PersonGroupIcon,
	PlusIcon,
	SilhouetteIcon,
} from '@navikt/aksel-icons'
import { fetcher, multiFetcherAll } from '@/api'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { Gruppe, GruppeIdent, useGrupper } from '@/utils/hooks/useGruppe'
import useBoolean from '@/utils/hooks/useBoolean'
import { OpprettGruppeDialog } from '@/pages/hjem/OpprettGruppeDialog'
import { HJEM_IKON_STOERRELSE, HjemBoks } from '@/pages/hjem/HjemBoks'
import { HjemLenkeliste, HjemListeLenke, HjemListeTekst } from '@/pages/hjem/HjemLenkeliste'

const ANTALL_GRUPPER = 2
const ANTALL_PERSONER_PER_GRUPPE = 2

type Navn = { fornavn?: string; mellomnavn?: string; etternavn?: string }

const PersonUnderliste = styled.ul`
	list-style: none;
	margin: 0;
	padding: 0;
`

const PersonLenke = styled(HjemListeLenke)`
	padding-left: var(--ax-space-40);
	padding-block: var(--ax-space-12);
`

const GruppeLenke = styled(HjemListeLenke)`
	&& {
		background-color: var(--ax-bg-accent-soft);
	}

	&&:hover {
		background-color: var(--ax-bg-accent-moderate-hover);
	}
`

const IngenPersoner = styled.li`
	padding: var(--ax-space-8) var(--ax-space-8) var(--ax-space-8) var(--ax-space-40);
	border-bottom: 1px solid var(--ax-border-neutral-subtle);
`

const antallPersonerTekst = (antall: number) => (antall === 1 ? '1 person' : `${antall} personer`)

const formaterNavn = (navn?: Navn) =>
	[navn?.fornavn, navn?.mellomnavn, navn?.etternavn].filter(Boolean).join(' ')

const useSistePersonerPerGruppe = (grupper: Gruppe[]) => {
	const gruppeUrler = grupper.map(
		(gruppe) =>
			`/dolly-backend/api/v1/gruppe/${gruppe.id}/page/0?pageSize=${ANTALL_PERSONER_PER_GRUPPE}`,
	)
	const {
		data: grupperMedIdenter,
		isLoading,
		error,
	} = useSWR<Gruppe[], Error>(gruppeUrler.length > 0 ? gruppeUrler : null, multiFetcherAll)

	const identerPerGruppe = new Map<number, GruppeIdent[]>()
	grupperMedIdenter?.forEach((gruppe) =>
		identerPerGruppe.set(gruppe.id, (gruppe.identer ?? []).slice(0, ANTALL_PERSONER_PER_GRUPPE)),
	)

	const alleIdenter = [...identerPerGruppe.values()].flat()
	const pdlfIdenter = alleIdenter.filter((i) => i.master !== 'PDL').map((i) => i.ident)
	const pdlIdenter = alleIdenter.filter((i) => i.master === 'PDL').map((i) => i.ident)

	const { data: pdlfPersoner, isLoading: loadingPdlf } = useSWR<any[], Error>(
		pdlfIdenter.length > 0 ? `/testnav-pdl-forvalter/api/v1/personer?identer=${pdlfIdenter}` : null,
		fetcher,
	)
	const { data: pdlPersoner, isLoading: loadingPdl } = useSWR<any, Error>(
		pdlIdenter.length > 0 ? `/person-service/api/v2/personer/identer?identer=${pdlIdenter}` : null,
		fetcher,
	)

	const navnPerIdent = new Map<string, string>()
	pdlfPersoner?.forEach((pdlfPerson) =>
		navnPerIdent.set(pdlfPerson?.person?.ident, formaterNavn(pdlfPerson?.person?.navn?.[0])),
	)
	pdlPersoner?.data?.hentPersonBolk?.forEach((pdlPerson: any) =>
		navnPerIdent.set(pdlPerson?.ident, formaterNavn(pdlPerson?.person?.navn?.[0])),
	)

	return {
		identerPerGruppe,
		navnPerIdent,
		loading: isLoading,
		loadingNavn: loadingPdlf || loadingPdl,
		error,
	}
}

const PersonRad = ({
	gruppeId,
	ident,
	navn,
	loadingNavn,
}: {
	gruppeId: number
	ident: string
	navn?: string
	loadingNavn: boolean
}) => (
	<li>
		<PersonLenke
			to={`/gruppe/${gruppeId}`}
			state={{ hovedperson: ident, visPerson: ident, sidetall: 0 }}
		>
			<SilhouetteIcon aria-hidden fontSize="1.25rem" />
			<HjemListeTekst>
				{loadingNavn && !navn ? (
					<Skeleton variant="text" width="60%" />
				) : (
					<BodyShort as="span">{navn || 'Ukjent navn'}</BodyShort>
				)}
			</HjemListeTekst>
			<BodyShort as="span" textColor="subtle">
				{ident}
			</BodyShort>
			<ChevronRightIcon aria-hidden fontSize="1.25rem" />
		</PersonLenke>
	</li>
)

const PersonUnderlisteInnhold = ({
	gruppeId,
	identer,
	navnPerIdent,
	loadingPersoner,
	loadingNavn,
}: {
	gruppeId: Gruppe['id']
	identer: GruppeIdent[]
	navnPerIdent: Map<string, string>
	loadingPersoner: boolean
	loadingNavn: boolean
}) => {
	if (loadingPersoner) {
		return (
			<IngenPersoner>
				<Skeleton variant="text" width="50%" />
			</IngenPersoner>
		)
	}

	if (identer.length === 0) {
		return (
			<IngenPersoner>
				<BodyShort textColor="subtle">Ingen personer i gruppen ennå.</BodyShort>
			</IngenPersoner>
		)
	}

	return identer.map((gruppeIdent) => (
		<PersonRad
			key={gruppeIdent.ident}
			gruppeId={gruppeId}
			ident={gruppeIdent.ident}
			navn={navnPerIdent.get(gruppeIdent.ident)}
			loadingNavn={loadingNavn}
		/>
	))
}

const GruppeMedPersoner = ({
	gruppe,
	identer,
	navnPerIdent,
	loadingPersoner,
	loadingNavn,
}: {
	gruppe: Gruppe
	identer: GruppeIdent[]
	navnPerIdent: Map<string, string>
	loadingPersoner: boolean
	loadingNavn: boolean
}) => (
	<li>
		<GruppeLenke to={`/gruppe/${gruppe.id}`}>
			<PersonGroupIcon aria-hidden fontSize="1.25rem" />
			<HjemListeTekst>
				<BodyShort as="span" weight="semibold">
					{gruppe.navn}
				</BodyShort>
			</HjemListeTekst>
			<BodyShort as="span" textColor="subtle">
				Gruppe #{gruppe.id} · {antallPersonerTekst(gruppe.antallIdenter)}
			</BodyShort>
			<ChevronRightIcon aria-hidden fontSize="1.25rem" />
		</GruppeLenke>
		<PersonUnderliste aria-label={`Siste personer i ${gruppe.navn}`}>
			<PersonUnderlisteInnhold
				gruppeId={gruppe.id}
				identer={identer}
				navnPerIdent={navnPerIdent}
				loadingPersoner={loadingPersoner}
				loadingNavn={loadingNavn}
			/>
		</PersonUnderliste>
	</li>
)

const GrupperMedPersoner = ({
	grupper,
	loadingGrupper,
	errorGrupper,
}: {
	grupper: Gruppe[]
	loadingGrupper: boolean
	errorGrupper?: Error
}) => {
	const { identerPerGruppe, navnPerIdent, loading, loadingNavn, error } =
		useSistePersonerPerGruppe(grupper)

	if (loadingGrupper) {
		return (
			<VStack gap="space-8">
				{Array.from({ length: ANTALL_GRUPPER }, (_, index) => (
					<Skeleton key={index} variant="rectangle" height="2.5rem" />
				))}
			</VStack>
		)
	}

	if (errorGrupper || error) {
		return <ErrorMessage showIcon>Klarte ikke å hente gruppene og personene dine.</ErrorMessage>
	}

	if (grupper.length === 0) {
		return (
			<InfoCard data-color="info">
				<InfoCard.Message icon={<InformationSquareIcon aria-hidden />}>
					Du har ingen grupper ennå. For å opprette personer i Dolly må du først lage en gruppe.
					Trykk på "Opprett gruppe" for å komme i gang.
				</InfoCard.Message>
			</InfoCard>
		)
	}

	return (
		<HjemLenkeliste aria-label="Siste grupper med personer">
			{grupper.map((gruppe) => (
				<GruppeMedPersoner
					key={gruppe.id}
					gruppe={gruppe}
					identer={identerPerGruppe.get(gruppe.id) ?? []}
					navnPerIdent={navnPerIdent}
					loadingPersoner={loading}
					loadingNavn={loadingNavn}
				/>
			))}
		</HjemLenkeliste>
	)
}

export const MinePersonerBoks = () => {
	const navigate = useNavigate()
	const [visOpprettGruppe, apneOpprettGruppe, lukkOpprettGruppe] = useBoolean(false)
	const { currentBruker } = useCurrentBruker()
	const brukerId = currentBruker?.representererTeam?.brukerId ?? currentBruker?.brukerId
	const { grupper, loading, error } = useGrupper(0, ANTALL_GRUPPER, brukerId)

	const sisteGrupper: Gruppe[] = grupper?.contents?.slice(0, ANTALL_GRUPPER) ?? []
	const sisteGruppe = sisteGrupper[0]
	const visOpprettPerson = sisteGruppe && currentBruker?.brukertype !== 'BANKID'

	return (
		<>
			<HjemBoks
				tittel="Mine personer"
				ikon={<SilhouetteIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
				handlinger={
					<>
						{visOpprettPerson && (
							<Button
								variant="primary"
								size="small"
								icon={<PlusIcon aria-hidden />}
								disabled={sisteGruppe.erLaast}
								onClick={() => navigate(`/gruppe/${sisteGruppe.id}/bestilling`)}
							>
								Opprett person
							</Button>
						)}
						<Button
							variant="secondary"
							size="small"
							icon={<PlusIcon aria-hidden />}
							onClick={apneOpprettGruppe}
						>
							Opprett gruppe
						</Button>
						<Button
							as={RouterLink}
							to="/gruppe"
							variant="tertiary"
							size="small"
							icon={<ChevronRightIcon aria-hidden />}
							iconPosition="right"
							style={{ marginLeft: 'auto' }}
						>
							Se alle grupper
						</Button>
					</>
				}
			>
				<BodyShort>
					Personene du oppretter eller importerer organiseres i grupper, for å holde orden på dem.
					Her ser du de sist opprettede gruppene dine med de nyeste personene.
				</BodyShort>
				<GrupperMedPersoner grupper={sisteGrupper} loadingGrupper={loading} errorGrupper={error} />
			</HjemBoks>
			{visOpprettGruppe && <OpprettGruppeDialog onClose={lukkOpprettGruppe} />}
		</>
	)
}
