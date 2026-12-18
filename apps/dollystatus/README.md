# Dollystatus

[Dollystatus](https://dollystatus.intern.dev.nav.no/) sjekker Dollys fagsystemer ved å opprette, verifisere og rydde testdata. Siden krever intern tilgang og innlogging med Nav-bruker via Azure AD.

## Slik kjøres sjekkene

- `POST /api/v1/testkjoringer` starter sjekker bare for systemer med utløpt cache. Cachetiden avhenger av resultatet: OK og UP gjelder i seks timer (`dollystatus.ttl.ok`), andre resultater i én time (`dollystatus.ttl.feil`).
- Frontend starter automatisk sjekker når `nesteAutomatiskeKjoring` har passert. Dette skjer bare for Azure-brukere mens en Dolly-fane er åpen og synlig.
- Dersom to eller flere besøkende går inn samtidig, vil de dele pågående kjøring i samme appinstans istedenfor å starte en hver. 
- `POST /api/v1/testkjoringer/feilede` starter sjekker for systemer med problemer. Svaret er 202 med `runId`. Endepunktet svarer 404 når ingen systemer har problemer, 409 når en kjøring pågår og 429 når det er under fem minutter siden forrige manuelle start.
- `POST /api/v1/testkjoringer/alle` starter alle sjekkene på nytt, også når alt er OK. Svaret er 202 med `runId`. Endepunktet svarer 409 når en kjøring pågår og 429 når det er under 15 minutter siden en av sjekkene sist ble startet.
- Panelene «Funksjonstester» og «Interne sjekker» har hver sin «Kjør alle på nytt». Knappen kjører alle sjekkene i panelet og er sperret i fem minutter etter at en av dem sist ble startet. PDL hører til funksjonstestene, men kjøres også med de interne sjekkene når MEDL krever det. Sperren ligger i minnet og nullstilles ved ny deploy eller restart.
- Frontend poller hvert andre sekund og viser fremdrift og resultat per fagsystem og miljø, med Q1/Q2 der systemet støtter det. SSE er et mulig forbedringspunkt her, men ble sløyfet for enklere oppsett i første omgang.
- PDL klargjøres først. Deretter kjøres Tags, Kontoregister, Pensjon, AAREG og Inntektstub før øvrige systemer. PDL-opprydding kjøres sist.
- Innen hver fase kjører opptil fire uavhengige grupper samtidig, inkludert tekniske sjekker. Hver gruppe venter på opprydding før neste test starter. Miljøene i samme fagsystem kjøres etter hverandre.
- Pensjon-testene deler én gruppe. Arena og Arbeidssøkerregisteret deler en annen, mens NOM og Skjermingsregister deler en tredje. Dette hindrer samtidige endringer i relaterte testdata. PDL-opprydding venter på alle gruppene.
- Opprydding får inntil tre nye forsøk ved feil som kan prøves på nytt. Systemer uten egnet opprydding har kun teknisk status for å ikke fylle opp med data.
- Tekniske sjekker prøves inntil to ganger til, med ti sekunders mellomrom, ved timeout, nettverksfeil, HTTP 408, 429 og 5xx. Dette styres av `functional-test.technical-status.retry-attempts` og `retry-delay`. Sjekkene mot dolly-backend deler ett vellykket svar fra `/internal/status` i halve ventetiden. Feilede svar deles ikke. Rapporterer dolly-backend at en tjeneste ikke er OK, hentes statusen på nytt før sjekken settes til DOWN.
- Eksisterende data på den dedikerte testidenten ryddes med fagsystemets slette- eller avslutningskall før ny oppretting. Oppryddingen etterkontrolleres, og preflight kjøres på nytt. Ved feil stoppes denne testen med oppryddingsfeil og vanlig Slack-varsling. Oppretting prøves ikke før oppryddingen er bekreftet.

### Statusoversikt og tilgang

`GET /api/v1/statusoversikt` leverer statusen som vises i statusindikatoren i dolly-frontend-headeren. Svaret inneholder `status`, `kjoringPagaar`, `sistOppdatert`, `nesteAutomatiskeKjoring`, `nesteManuelleKjoringTidligst` og `problemer`. Hvert problem inneholder `systemId`, `navn`, `miljo`, `tilstand`, `melding` og `tidspunkt`.

- `FEIL` betyr at en funksjonstest har tilstanden `PREFLIGHT_FAILED`, `CREATE_FAILED`, `VERIFY_FAILED` eller `VERIFY_TIMEOUT`.
- `ADVARSEL` betyr at en test er `BLOCKED` eller `CLEANUP_FAILED`, eller at en teknisk sjekk har status `DOWN`.
- `UKJENT` vises når ingen sjekk er fullført, eller når det nyeste resultatet er eldre enn `dollystatus.utdatert-etter` (standard `PT6H`).
- `OK` vises når ingen av de andre reglene gjelder.

`nesteManuelleKjoringTidligst` gjelder «Kjør feilende tester på nytt» (fem minutters sperre) når det finnes problemer, og «Kjør alle tester på nytt» (15 minutters sperre) når det ikke finnes problemer. Feltet er `null` mens en kjøring pågår.

API-et krever et Azure-token for en bruker. Tokenet må ha `scp` og en `oid` som er ulik `sub`, og det kan ikke ha `idtyp=app`. TokenX-brukere, inkludert BankID-brukere via dolly-frontend, kan bare lese `GET /api/v1/statusoversikt`. App-tokens med `idtyp=app` og tokens fra ukjente issuere avvises. Wonderwall hopper over innlogging for `/api/**`, slik at Spring kan validere tokenet.

Nais-manifestet gir inbound-tilgang til `dolly-frontend`, `dolly-frontend-dev`, `dolly-idporten` og `dolly-auth-local`. dolly-frontend bruker gateway-ruten `/testnav-dollystatus`. Lokalt brukes `https://dollystatus.intern.dev.nav.no` via `dolly-auth-local`.

Fagsystemenes klienter og kommandoer ligger i egne mapper under `src/main/java/no/nav/testnav/apps/statusfrontend/fagsystem`. Aktivering, tidsfrister og adresser styres i [application.yml](src/main/resources/application.yml).

Ved feil i fagsystemtestene logger koordinatoren kjørings-ID, fagsystem, miljø, fase, feiltype og HTTP-status når den er tilgjengelig. Opprettings- og oppryddingsfeil logges separat, slik at en oppryddingsfeil ikke skjuler den opprinnelige feilen. Payload, responsbody og token logges ikke.

KRR har faste feilkoder for avviste responser. Koden vises i feilmeldingen på statussida og som `responsfeil` i loggen. KRR skiller mellom tom eller ugyldig respons, ugyldig kontaktoppføring, avvikende personident og manglende kontakt-ID. Feilkodene inneholder ingen verdier fra responsen, og endrer ikke kravene til vellykket opprydding.

KRR logger HTTP-status fra hvert sletteforsøk. Ved verifiseringstimeout logges siste observerte responsform (objekt eller liste), antall felt eller elementer og boolske statusflagg. Ingen feltverdier, kontakt-ID-er eller kontaktopplysninger logges. Diagnostikken endrer ikke hvilke svar som godtas som vellykket sletting.

Ved manglende ID-felt, blank ID eller ugyldig datatype logger KRR også kjørings-ID, JSON-datatypen til ID-feltet og boolske flagg for blank ID, registrering og kontaktdata. En eksplisitt `id: null` godtas uten advarsel, siden KRR beholder kontaktdata uten ID etter sletting. Ingen ID-er eller kontaktverdier logges.

KRR-opprydding henter kontaktoppføringene for testidenten via `POST /api/v2/person/kontaktinformasjon/soek` og sletter hver unike kontakt-ID med `DELETE /api/v2/kontaktinformasjon/{id}`, slik frontend gjør. Slettingene kjøres etter hverandre via dolly-proxy. Preflight og etterkontrollen godtar tomt oppslag eller kontaktoppføringer med `id: null`, selv om kontaktdata ligger igjen. HTTP 404 fra én sletting er ikke nok; et nytt oppslag må bekrefte at ingen kontakt-ID-er gjenstår. Ved nytt forsøk hentes gjenværende ID-er på nytt. Manglende ID-felt, ugyldig ID eller respons, og en annen personident i svaret stopper oppryddingen før sletting.

Etter oppretting krever KRR-testen nøyaktig én kontaktoppføring med brukbar ID og forventede kontaktdata. Dermed kan testen gjentas selv om kontaktdata ligger igjen etter sletting, uten at duplikater eller gamle data med `id: null` gir godkjent verifisering.

NOM-testen er midlertidig slått av (`functional-test.nom.enabled: false`). Siden 17.12.2026 svarer NOM med HTTP 500 når `opprettRessurs` skal reaktivere en avsluttet ressurs på testidenten. Vanlige Dolly-bestillinger på nye identer virker.

NOM bruker startdato to dager tilbake og sluttdato i går, slik at testen kan gjentas samme dag. Ved gjenoppretting godtas også startdatoen fra preflight, men bare på samme ressurs-ID og med forventet person og navn. En eksisterende aktiv ressurs avsluttes først. Oppryddingen kontrollerer sluttdato og ressurs-ID før testen fortsetter.

NOM kan avvise opprettelsen med HTTP 409 hvis en organisasjonstilknytning fortsatt er aktiv, selv om ressursens sluttdato har passert. Da slår Dolly-status opp ressursen på nytt. Hvis den fortsatt er den samme avsluttede testressursen fra forhåndskontrollen, avslutter Dolly-status den på nytt, verifiserer oppryddingen og prøver opprettelsen én gang til.

Brregstub rydder rolleoversikten for testidenten og testorganisasjonen. Organisasjonen slettes bare hvis alle registrerte roller tilhører testidenten, uavhengig av hvilken dato restene ble opprettet. Roller for andre personer, manglende miljøstøtte og ugyldige oppslag gir fortsatt stopp, ikke en bredere sletting.

Skjermingsregisterets oppslag returnerer bare aktive skjerminger. Etter opprydding godtas derfor HTTP 404 eller en avsluttet skjerming med forventede testdata. Verifisering etter oppretting krever fortsatt aktiv skjerming. Ved verifiseringstimeout logges siste observerte status som boolske verdier, uten persondata.

**Testidenten er rekvirert og dedikert til Dollystatus.** Personen angitt i `functional-test.pdl.ident` slettes fra pdl-forvalter ved opprydding etter fullført preflight, også hvis den fantes før kjøringen. 

Cache og kjørelås ligger i minnet og nullstilles ved restart. [Nais-manifestet](config.yml) bruker én replika; flere eventuelle instanser deler ikke cache eller kjørelås.

Kjøringshistorikk beholdes i 24 timer etter at kjøringen er ferdig. Utløpte kjøringer fjernes ved oppslag, oppstart eller fullføring av en kjøring, uten en bakgrunnsjobb. Oppslag på utløpte kjørings-ID-er gir HTTP 404. Pågående kjøringer og fagsystemenes statuscache slettes ikke av denne oppryddingen.

## Lokal kjøring

Du trenger Node.js og pnpm. Private npm-pakker krever GitHub-token i brukerens `.npmrc`.

### Frontend med mockdata

Start frontend fra `apps/dollystatus/src/main/js`:

```bash
pnpm install --frozen-lockfile
pnpm start
```

Åpne `http://localhost:3000`. Siden viser alle fagsystemene med mockdata fra MSW i nettleseren, uten backend eller innlogging. Bruk denne modusen til designarbeid. «Kjør på nytt» og «Kjør alle på nytt» viser «Kjører» i fire sekunder og deretter OK. Mockene ligger i `src/mocks/` og er ikke med i produksjonsbygget.

### Funksjonell kjøring mot backend

Funksjonell kjøring krever i tillegg Java 25 og tilgang til interne Nav-tjenester.

Start backend fra `apps/dollystatus`:

Start frontend i en annen terminal, fra `apps/dollystatus/src/main/js`:

```bash
pnpm start:functional
```

Åpne `http://localhost:3000`. Vite videresender API- og innloggingskall til backend på port 8080. Lokal innlogging går via `dolly-auth-local`.

Lokalprofilen aktiverer **kun PDL** og bruker `testnav-pdl-forvalter-dev`. Deployet profil bruker `testnav-pdl-forvalter` og aktiverer alle konfigurerte sjekker, inkludert tekniske statuser. En vellykket lokal kjøring verifiserer derfor ikke hele den deployede flyten.

## Deploy og Slack

Appen deployes til `dev-gcp`, namespace `dolly`, som `testnav-dollystatus`. [Workflowen](../../.github/workflows/app.dollystatus.yml) bruker `config.yml` og Spring-profilen `prod`.

Før deploy må følgende være på plass:

- Downstream-tjenestene må ha deployede tilgangsregler som tillater `testnav-dollystatus`. Reglene finnes i deres Nais-manifester; det er ikke nok at de ligger i Git.
- Fullmakt krever oppdatert `dolly-proxy` med ingressen `https://fullmakt.intern.dev.nav.no` og TokenX-audience `dev-gcp:repr:fullmakt`.
- Secreten `dollystatus-slack-secret` må finnes i `dev-gcp/dolly`. Manifestet krever den, også når Slack-varsling er deaktivert.
- Slack-agenten må være invitert til kanalen `dolly-status`. Denne gjenbrukes og kan finnes under "add agents and apps" og deretter søke etter "Dolly Rapportering".

Secreten skal inneholde disse verdiene for å aktivere varsling:

| Nøkkel | Verdi |
| --- | --- |
| `SLACK_CHANNEL` | `*CHANNEL ID*` |
| `SLACK_TOKEN` | Bot-token med tillatelse til å sende meldinger i kanalen |
| `DOLLYSTATUS_SLACK_ENABLED` | `true` |

Slack varsler når en utført sjekk feiler, inkludert ved oppryddingsfeil eller teknisk status DOWN. Samme system og miljø varsles ikke på nytt før sjekken har lykkes og deretter feiler igjen. Blokkerte og ikke-kjørte tester gir ikke varsel, og det sendes ingen friskmelding per system. Når en kjøring er ferdig og ingen av de varslede sjekkene lenger er røde, sendes én friskmelding: «Alle sjekker som feilet i dollystatus, er grønne igjen.»

Etter en full kjøring der alle aktiverte sjekker lykkes, sendes én grønn melding: «Alle dollystatus tester kjørte vellykket!» Dette krever vellykket opprydding og teknisk status UP. Manuelle enkeltkjøringer og kjøringer som hopper over sjekker med gyldig cache, gir ingen grønn melding. Varsling er deaktivert som standard. Pass på at token ikke legges i Git.

Etter deploy: åpne siden med en autentisert bruker og kontroller resultater, opprydding og Slack-varsling. Første besøk starter de aktiverte sjekkene.

## Tester

Fra `apps/dollystatus`:

```bash
../../gradlew test dollyValidation
```

Fra `apps/dollystatus/src/main/js`:

```bash
pnpm test
pnpm build
```
