# Organisasjon Forvalter
Forvalter som oppretter og deretter deployer organisasjoner basert på innsendte kriterier. Håndterer også status per
orgnr når de sendes videre mot EREG.

## Sjekk av organisasjonsnummer

Hvis oppslaget i q4 feiler, logger tjenesten en advarsel og kan bruke nummeret uten bekreftelse fra q4.
Feil i andre oppslag stopper bestillingen. Hvis nummeret allerede finnes i et miljø, prøver tjenesten et nytt nummer.

## Lokal kjøring
* [Generelt.](../../docs/modules/ROOT/pages/local/local_general.adoc)
* [Secret Manager.](../../docs/modules/ROOT/pages/local/local_secretmanager.adoc)
* [Database i GCP.](../../docs/modules/ROOT/pages/local/gcp_db.adoc)