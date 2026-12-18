import SubOverskrift from '@/components/ui/subOverskrift/SubOverskrift'
import { PdlDataVisning } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlDataVisning'
import { ErrorBoundary } from '@/components/ui/appError/ErrorBoundary'
import { Ident } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlDataTyper'

interface PdlMiljoeValues {
	bankIdBruker: boolean
	ident: Ident
	miljoe: string
}

export const PdlPersonMiljoeInfo = ({ bankIdBruker, ident, miljoe }: PdlMiljoeValues) => {
	return (
		<ErrorBoundary>
			<div>
				<SubOverskrift label="PDL" iconKind="vis-tps-data" />
				<PdlDataVisning ident={ident} bankIdBruker={bankIdBruker} miljoe={miljoe} />
				<p>
					<i>
						Hold pekeren over PDL/miljø, eller gå dit med tastaturet, for å hente dataene som finnes
						på personen i PDL. Blå betyr at dataene ikke er hentet. Etter henting er knappen grønn
						hvis personen finnes i miljøet, og rød hvis personen ikke finnes eller hentingen feilet.
					</i>
				</p>
			</div>
		</ErrorBoundary>
	)
}
