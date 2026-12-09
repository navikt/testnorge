import { ActionMenu } from '@navikt/ds-react'
import { AdminAccessDenied } from '@/pages/adminPages/AdminAccessDenied'
import { CreateNyhetForm } from '@/pages/adminPages/dollyNyheter/CreateNyhetForm'
import { useErDollyAdmin } from '@/utils/DollyAdmin'

export default function DollyNyheterPage() {
	const isAdmin = useErDollyAdmin()

	if (!isAdmin) {
		return <AdminAccessDenied />
	}

	return (
		<>
			<h1>Administrer nyheter</h1>
			<p>Her kan du opprette nyheter som vises på hjem-siden i Dolly.</p>
			<ActionMenu.Divider style={{ marginTop: '20px' }} />
			<CreateNyhetForm />
		</>
	)
}
