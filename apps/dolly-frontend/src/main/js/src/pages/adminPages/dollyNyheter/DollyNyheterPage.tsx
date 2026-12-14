import { ActionMenu, BodyLong } from '@navikt/ds-react'
import { AdminAccessDenied } from '@/pages/adminPages/AdminAccessDenied'
import { OpprettNyhetForm } from '@/pages/adminPages/dollyNyheter/OpprettNyhetForm'
import { useErDollyAdmin } from '@/utils/DollyAdmin'

export default function DollyNyheterPage() {
	const isAdmin = useErDollyAdmin()

	if (!isAdmin) {
		return <AdminAccessDenied />
	}

	return (
		<>
			<h1>Administrer nyheter</h1>
			<BodyLong>Her kan du opprette nyheter som vises på hjem-siden i Dolly.</BodyLong>
			<ActionMenu.Divider style={{ marginTop: '20px' }} />
			<OpprettNyhetForm />
		</>
	)
}
