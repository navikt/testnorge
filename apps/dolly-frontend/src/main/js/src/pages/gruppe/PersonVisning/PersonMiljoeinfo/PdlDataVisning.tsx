import React, { useState } from 'react'
import './DataVisning.less'
import 'rc-tooltip/assets/bootstrap_white.css'
import Icon from '@/components/ui/icon/Icon'
import { PdlVisning } from '@/components/fagsystem/pdl/visning/PdlVisning'
import { Ident } from '@/pages/gruppe/PersonVisning/PersonMiljoeinfo/PdlDataTyper'
import DollyTooltip from '@/components/ui/button/DollyTooltip'
import { usePdlMiljoeinfo } from '@/utils/hooks/usePdlPerson'
import { TestComponentSelectors } from '#/mocks/Selectors'
import { MiljoeKnapp, MiljoeStatus } from '@/components/ui/miljoeKnapp/MiljoeKnapp'

type PdlDataVisningProps = {
	ident?: Ident | string
	bankIdBruker?: boolean
	miljoe?: string
}

export const ApiFeilmelding = ({ feil }) => {
	return (
		<div className="flexbox--align-center">
			<Icon size={20} kind="report-problem-circle" />
			<div>
				<pre className="api-feilmelding" style={{ fontSize: '1.25em', marginLeft: '5px' }}>
					{feil}
				</pre>
			</div>
		</div>
	)
}

const PdlPersonInfo = ({ ident, hentQ1 = false }) => {
	const { pdlData, loading, error } = usePdlMiljoeinfo(ident.ident || ident, hentQ1)
	if (error) {
		return <ApiFeilmelding feil={error} />
	}
	return <PdlVisning pdlData={pdlData} loading={loading} miljoeVisning />
}

interface PdlMiljoeKnappProps {
	ident: Ident | string
	hentQ1: boolean
	label: string
}

const PdlMiljoeKnapp = ({ ident, hentQ1, label }: PdlMiljoeKnappProps) => {
	const [harApnet, setHarApnet] = useState(false)
	const identString = typeof ident === 'string' ? ident : ident?.ident
	const { pdlData, loading, error } = usePdlMiljoeinfo(identString, hentQ1, harApnet)
	const status: MiljoeStatus = !harApnet
		? 'ikkeHentet'
		: loading
			? 'laster'
			: error || !pdlData?.hentPerson
				? 'feil'
				: 'funnet'

	return (
		<DollyTooltip
			useExternalTooltip={true}
			testLocator={TestComponentSelectors.HOVER_MILJOE}
			content={<PdlPersonInfo ident={ident} hentQ1={hentQ1} />}
			align={{
				offset: [0, -10],
			}}
			overlayStyle={{ opacity: 1 }}
			// Data maa hentes paa nytt hver gang i tilfelle endringer gjort direkte paa person
			destroyTooltipOnHide={{ keepParent: false }}
			externalTrigger={['hover', 'focus']}
			externalOnVisibleChange={(visible: boolean) => visible && setHarApnet(true)}
		>
			<MiljoeKnapp label={label} status={status} />
		</DollyTooltip>
	)
}

export const PdlDataVisning = ({ ident, bankIdBruker, miljoe }: PdlDataVisningProps) => {
	if (!ident) {
		return null
	}

	return (
		<div className="flexbox--flex-wrap">
			<PdlMiljoeKnapp ident={ident} hentQ1={false} label="PDL" />
			{(!bankIdBruker || miljoe === 'q1') && (
				<PdlMiljoeKnapp ident={ident} hentQ1={true} label="Q1" />
			)}
		</div>
	)
}
