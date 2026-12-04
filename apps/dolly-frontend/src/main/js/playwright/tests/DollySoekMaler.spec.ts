import { expect, test } from '#/globalSetup'
import { TestComponentSelectors } from '#/mocks/Selectors'
import { dollySearchMock, fagsystemTyperMock } from '#/mocks/BasicMocks'

test('Dolly-søk mal vises gruppert og formatert på Mine maler', async ({ page }) => {
	await page.goto('')
	await page.getByTestId(TestComponentSelectors.BUTTON_PROFIL).click()
	await page.getByTestId(TestComponentSelectors.BUTTON_PROFIL_MINE_MALER).click()

	await page.getByTestId(TestComponentSelectors.TOGGLE_MALER_DOLLYSOEK).click()
	const panel = page.getByRole('tabpanel')
	await expect(panel.getByText('Mitt Dolly-søk')).toBeVisible()
	await panel.locator('button[aria-expanded="false"]').first().click()

	await expect(panel.getByRole('heading', { name: 'Fagsystemer' })).toBeVisible()
	await expect(panel.getByRole('heading', { name: 'Personinformasjon' })).toBeVisible()
	await expect(panel.getByRole('heading', { name: 'Adresser' })).toBeVisible()

	await expect(panel.getByText('Kvinne', { exact: true })).toBeVisible()
	await expect(panel.getByText('Har barn', { exact: true })).toBeVisible()
	await expect(panel.getByText('0301', { exact: true })).toBeVisible()
})

test('Opprett ny mal fra Dolly-søk', async ({ page }) => {
	await page.route(/testnav-dolly-search-service\/api\/v1\/personer/, (route) =>
		route.fulfill({ body: JSON.stringify(dollySearchMock) }),
	)
	await page.route(/testnav-dolly-search-service\/api\/v1\/personer\/typer/, (route) =>
		route.fulfill({ body: JSON.stringify(fagsystemTyperMock) }),
	)

	await page.goto('')
	await page.getByTestId(TestComponentSelectors.BUTTON_HEADER_FINNPERSON).click()
	await page.getByTestId(TestComponentSelectors.BUTTON_HEADER_DOLLYSOEK).click()
	await expect(
		page
			.locator('h1')
			.getByText(/Søk etter personer i Dolly/)
			.first(),
	).toBeVisible()

	await expect(page.getByText('Bruker/team')).toBeVisible()
	await expect(page.getByText('Velg mal for søk')).toBeVisible()

	const opprettMalKnapp = page.getByTestId(
		TestComponentSelectors.BUTTON_BESTILLINGDETALJER_OPPRETT_MAL,
	)
	await expect(opprettMalKnapp).toBeDisabled()

	await page.getByTestId(TestComponentSelectors.EXPANDABLE_PERSONINFORMASJON).click()
	await page.getByTestId(TestComponentSelectors.TOGGLE_HAR_VERGE).click()
	await expect(opprettMalKnapp).toBeEnabled()

	await opprettMalKnapp.click()
	await expect(page.getByRole('heading', { name: 'Opprett mal fra søk' })).toBeVisible()
	const lagreMalKnapp = page.getByRole('button', { name: 'Lagre mal' })
	await expect(lagreMalKnapp).toBeDisabled()
	await page.getByLabel('Navn på mal').fill('Min nye Dolly-søk mal')
	await expect(lagreMalKnapp).toBeEnabled()
})

test('Avvist Dolly-søk mal holder dialogen åpen med feilmelding', async ({ page }) => {
	await page.route(/testnav-dolly-search-service\/api\/v1\/personer/, (route) =>
		route.fulfill({ body: JSON.stringify(dollySearchMock) }),
	)
	await page.route(/testnav-dolly-search-service\/api\/v1\/personer\/typer/, (route) =>
		route.fulfill({ body: JSON.stringify(fagsystemTyperMock) }),
	)
	await page.route(/testnav-template-search-service\/api\/v1\/dolly\/maler\/personer$/, (route) =>
		route.fulfill({
			status: 400,
			contentType: 'application/json',
			body: JSON.stringify({
				status: 400,
				error: 'Bad Request',
				message: 'Malnavn kan ikke være lengre enn 100 tegn.',
			}),
		}),
	)

	await page.goto('')
	await page.getByTestId(TestComponentSelectors.BUTTON_HEADER_FINNPERSON).click()
	await page.getByTestId(TestComponentSelectors.BUTTON_HEADER_DOLLYSOEK).click()
	await page.getByTestId(TestComponentSelectors.EXPANDABLE_PERSONINFORMASJON).click()
	await page.getByTestId(TestComponentSelectors.TOGGLE_HAR_VERGE).click()

	await page.getByTestId(TestComponentSelectors.BUTTON_BESTILLINGDETALJER_OPPRETT_MAL).click()
	await page.getByLabel('Navn på mal').fill('For langt navn')
	await page.getByRole('button', { name: 'Lagre mal' }).click()

	await expect(page.getByText('Malnavn kan ikke være lengre enn 100 tegn.')).toBeVisible()
	await expect(page.getByRole('heading', { name: 'Opprett mal fra søk' })).toBeVisible()
})

test('Gammelt lagringssvar påvirker ikke en dialog som er åpnet på nytt', async ({ page }) => {
	let slippSvar: () => void = () => {}
	const svarSluppet = new Promise<void>((resolve) => (slippSvar = resolve))

	await page.route(/testnav-dolly-search-service\/api\/v1\/personer/, (route) =>
		route.fulfill({ body: JSON.stringify(dollySearchMock) }),
	)
	await page.route(/testnav-dolly-search-service\/api\/v1\/personer\/typer/, (route) =>
		route.fulfill({ body: JSON.stringify(fagsystemTyperMock) }),
	)
	await page.route(
		/testnav-template-search-service\/api\/v1\/dolly\/maler\/personer$/,
		async (route) => {
			await svarSluppet
			await route.fulfill({
				status: 400,
				contentType: 'application/json',
				body: JSON.stringify({ status: 400, message: 'Gammel feil fra forrige lagring.' }),
			})
		},
	)

	await page.goto('')
	await page.getByTestId(TestComponentSelectors.BUTTON_HEADER_FINNPERSON).click()
	await page.getByTestId(TestComponentSelectors.BUTTON_HEADER_DOLLYSOEK).click()
	await page.getByTestId(TestComponentSelectors.EXPANDABLE_PERSONINFORMASJON).click()
	await page.getByTestId(TestComponentSelectors.TOGGLE_HAR_VERGE).click()

	const opprettMalKnapp = page.getByTestId(
		TestComponentSelectors.BUTTON_BESTILLINGDETALJER_OPPRETT_MAL,
	)
	await opprettMalKnapp.click()
	await page.getByLabel('Navn på mal').fill('Første forsøk')
	const lagreRequest = page.waitForRequest(/template-search-service\/api\/v1\/dolly\/maler/)
	await page.getByRole('button', { name: 'Lagre mal' }).click()
	await lagreRequest
	await page.getByRole('button', { name: 'Avbryt' }).click()

	await opprettMalKnapp.click()
	await page.getByLabel('Navn på mal').fill('Andre forsøk')
	const lagreResponse = page.waitForResponse(/template-search-service\/api\/v1\/dolly\/maler/)
	slippSvar()
	await lagreResponse

	await expect(page.getByText('Gammel feil fra forrige lagring.')).toBeHidden()
	await expect(page.getByLabel('Navn på mal')).toHaveValue('Andre forsøk')
	await expect(page.getByRole('button', { name: 'Lagre mal' })).toBeEnabled()
})
