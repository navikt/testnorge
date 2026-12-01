import { useNavigate } from 'react-router'
import useSWR from 'swr'
import { BodyShort, Button, Detail, ErrorMessage, Skeleton, VStack } from '@navikt/ds-react'
import { ChevronRightIcon, PlusIcon, SilhouetteIcon } from '@navikt/aksel-icons'
import { fetcher, multiFetcherAll } from '@/api'
import { useCurrentBruker } from '@/utils/hooks/useBruker'
import { Gruppe, GruppeIdent, useGrupper } from '@/utils/hooks/useGruppe'
import { HJEM_IKON_STOERRELSE, HjemBoks } from '@/pages/hjem/HjemBoks'
import { HjemLenkeliste, HjemListeLenke, HjemListeTekst } from '@/pages/hjem/HjemLenkeliste'

const ANTALL_PERSONER = 3

type Navn = { fornavn?: string; mellomnavn?: string; etternavn?: string }

type SistePerson = {
	ident: string
	gruppeId: number
	master: string
	sisteBestillingId: number
}

const formaterNavn = (navn?: Navn) =>
	[navn?.fornavn, navn?.mellomnavn, navn?.etternavn].filter(Boolean).join(' ')

const finnSistePersoner = (grupper: Gruppe[]): SistePerson[] =>
	grupper
		.flatMap((gruppe) =>
			(gruppe.identer ?? []).map((gruppeIdent: GruppeIdent) => ({
				ident: gruppeIdent.ident,
				gruppeId: gruppe.id,
				master: gruppeIdent.master,
				sisteBestillingId: Math.max(0, ...(gruppeIdent.bestillingId ?? [])),
			})),
		)
		.sort((a, b) => b.sisteBestillingId - a.sisteBestillingId)
		.slice(0, ANTALL_PERSONER)

const useSistePersoner = (grupper: Gruppe[]) => {
	const gruppeUrler = grupper.map(
		(gruppe) => `/dolly-backend/api/v1/gruppe/${gruppe.id}/page/0?pageSize=${ANTALL_PERSONER}`,
	)
	const {
		data: grupperMedIdenter,
		isLoading: loadingIdenter,
		error: errorIdenter,
	} = useSWR<Gruppe[], Error>(gruppeUrler.length > 0 ? gruppeUrler : null, multiFetcherAll)

	const sistePersoner = grupperMedIdenter ? finnSistePersoner(grupperMedIdenter) : []
	const pdlfIdenter = sistePersoner.filter((p) => p.master !== 'PDL').map((p) => p.ident)
	const pdlIdenter = sistePersoner.filter((p) => p.master === 'PDL').map((p) => p.ident)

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
		sistePersoner,
		navnPerIdent,
		loading: loadingIdenter,
		loadingNavn: loadingPdlf || loadingPdl,
		error: errorIdenter,
	}
}

const PersonRad = ({
	person,
	navn,
	loadingNavn,
}: {
	person: SistePerson
	navn?: string
	loadingNavn: boolean
}) => (
	<li>
		<HjemListeLenke
			to={`/gruppe/${person.gruppeId}`}
			state={{ hovedperson: person.ident, visPerson: person.ident, sidetall: 0 }}
		>
			<Detail textColor="subtle">{person.ident}</Detail>
			<HjemListeTekst>
				{loadingNavn && !navn ? (
					<Skeleton variant="text" width="60%" />
				) : (
					<BodyShort as="span" weight="semibold">
						{navn || 'Ukjent navn'}
					</BodyShort>
				)}
			</HjemListeTekst>
			<Detail textColor="subtle">Gruppe #{person.gruppeId}</Detail>
			<ChevronRightIcon aria-hidden fontSize="1.25rem" />
		</HjemListeLenke>
	</li>
)

const SistePersoner = ({
	grupper,
	loadingGrupper,
	errorGrupper,
}: {
	grupper: Gruppe[]
	loadingGrupper: boolean
	errorGrupper?: Error
}) => {
	const { sistePersoner, navnPerIdent, loading, loadingNavn, error } = useSistePersoner(grupper)

	if (loadingGrupper || loading) {
		return (
			<VStack gap="space-8">
				{Array.from({ length: ANTALL_PERSONER }, (_, index) => (
					<Skeleton key={index} variant="rectangle" height="2.5rem" />
				))}
			</VStack>
		)
	}

	if (errorGrupper || error) {
		return <ErrorMessage showIcon>Klarte ikke å hente personene dine.</ErrorMessage>
	}

	if (sistePersoner.length === 0) {
		return <BodyShort textColor="subtle">Du har ingen personer ennå.</BodyShort>
	}

	return (
		<HjemLenkeliste aria-label="Sist opprettede personer">
			{sistePersoner.map((person) => (
				<PersonRad
					key={person.ident}
					person={person}
					navn={navnPerIdent.get(person.ident)}
					loadingNavn={loadingNavn}
				/>
			))}
		</HjemLenkeliste>
	)
}

export const MinePersonerBoks = () => {
	const navigate = useNavigate()
	const { currentBruker } = useCurrentBruker()
	const brukerId = currentBruker?.representererTeam?.brukerId ?? currentBruker?.brukerId
	const { grupper, loading, error } = useGrupper(0, ANTALL_PERSONER, brukerId)

	const sisteGrupper: Gruppe[] = grupper?.contents?.slice(0, ANTALL_PERSONER) ?? []
	const sisteGruppe = sisteGrupper[0]
	const visOpprettKnapp = sisteGruppe && currentBruker?.brukertype !== 'BANKID'

	return (
		<HjemBoks
			tittel="Mine personer"
			ikon={<SilhouetteIcon aria-hidden fontSize={HJEM_IKON_STOERRELSE} />}
			handlinger={
				visOpprettKnapp && (
					<Button
						variant="primary"
						size="small"
						icon={<PlusIcon aria-hidden />}
						disabled={sisteGruppe.erLaast}
						onClick={() => navigate(`/gruppe/${sisteGruppe.id}/bestilling`)}
					>
						Opprett ny person
					</Button>
				)
			}
		>
			<BodyShort>
				Personer tilhører alltid en gruppe. Her ser du de siste personene du har opprettet eller
				importert.
			</BodyShort>
			<SistePersoner grupper={sisteGrupper} loadingGrupper={loading} errorGrupper={error} />
		</HjemBoks>
	)
}
