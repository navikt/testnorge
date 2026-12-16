![Build](https://github.com/navikt/dolly-backend/workflows/Build/badge.svg)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=navikt_dolly-backend&metric=alert_status)](https://sonarcloud.io/dashboard?id=navikt_dolly-backend)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=navikt_dolly-backend&metric=coverage)](https://sonarcloud.io/dashboard?id=navikt_dolly-backend)
[![Lines of Code](https://sonarcloud.io/api/project_badges/measure?project=navikt_dolly-backend&metric=ncloc)](https://sonarcloud.io/dashboard?id=navikt_dolly-backend)
[![Duplicated Lines (%)](https://sonarcloud.io/api/project_badges/measure?project=navikt_dolly-backend&metric=duplicated_lines_density)](https://sonarcloud.io/dashboard?id=navikt_dolly-backend)

# Dolly-backend

Backend for Dolly som behandler bestillinger og requests fra frontenden og sender disse videre inn i de diverse
systemene hvor testidenter skal ha tilegnet informasjon.

Applikasjonen legger også ved potensielle standard verdier som kreves i API vi er knyttet mot, men som ikke brukerene
trenger å ha noe forhold til under utfylling av bestilling. Noe data blir persistert i postgres db, som f.eks brukerne
av Dolly, bestillingskriterier, hvem som har sendt de inn og status på disse.

## Lokal kjøring

* [Generelt.](../../docs/modules/ROOT/pages/local/local_general.adoc)
* [Secret Manager.](../../docs/modules/ROOT/pages/local/local_secretmanager.adoc)
* [Database i GCP.](../../docs/modules/ROOT/pages/local/gcp_db.adoc)
* [OpenSearch.](../../docs/modules/ROOT/pages/local/local_opensearch.adoc)

Evt midlertidig påloggingssinfo for OpenSearch i lokal kjøring:

>nais opensearch credentials bestillinger --team dolly --environment dev --permission ADMIN --ttl 14d 

## Tidsgrenser ved dokumentinnsending

Frontend laster opp dokumentene i deler på inntil 4 MiB Base64 til backend. Backend sender deretter store dokumenter i deler til
`testnav-dolly-proxy`, som setter sammen journalposten og sender den til Dokarkiv.
`testnav-joark-dokument-service` brukes til uthenting og er ikke med i innsendingen.

`DokarkivClient.OPERATION_TIMEOUT` er 2 minutter og begrenser ventetiden frem til neste ferdige miljøstatus.
Denne ventetiden inkluderer opplasting til proxy og journalpostkallet. Fristen starter på nytt når en miljøstatus
kommer, så den er ikke en absolutt totalfrist for bestillinger med flere miljøer.

`DokarkivConsumer` har en HTTP-svartidsgrense på to minutter for alle Dokarkiv-kall.
Den begrenser ventetiden mellom lesinger av HTTP-responsen, ikke samlet kjøretid.
`DokarkivPostCommand` har ingen egen timeout.
Proxy- og Dokarkiv-ingressenes nåværende tidsgrense er 300 sekunder.
Andre fagsystemer beholder sine tidsgrenser.

## Minne ved dokumentinnsending

Backend lager én dokumentdel om gangen ved opplasting til proxy og venter på svar før neste del.
Den oppretter ikke en liste med kopier av alle dokumentdelene.

`-XX:MaxRAMPercentage=60.0` gir JVM-en omtrent 1,2 GiB heap med pod-grensen på 2 GiB i test.
Resten av pod-minnet er tilgjengelig for blant annet nettverksbuffere, tråder og JVM-metadata.
`-XX:+ExitOnOutOfMemoryError` avslutter JVM-en ved minnefeil, slik at Kubernetes starter containeren på nytt.
Pågående opplastinger som bare ligger i minnet, må da startes på nytt.

Gradle-testprosessen har en heap-grense på 1 GiB for å kunne kjøre hele testsuiten med de store dokumenttestene.

## Sletting i Aa-registeret

I personvisningen kan brukeren slette ett arbeidsforhold i miljøet som vises. Frontend kaller `DELETE /testnav-dolly-proxy/aareg/{miljoe}/api/v1/arbeidsforhold/{navArbeidsforholdId}` direkte, uten å gå via dolly-backend, og henter arbeidsforholdene på nytt etterpå. Bestillingene oppdateres ikke.

Ved sletting av en ident eller gruppe sletter `AaregClient.release` arbeidsforholdene til personen i `q1`, `q2` og `q4`, slik de andre fagsystemene rydder i `release`. Aa-registeret kan da også fjerne tilknyttede testarbeidsforhold i andre roller og via historiske identer. Feil i Aa-registeret stopper ikke den lokale slettingen.

Begge kallene går via skriveruten for Aareg i `testnav-dolly-proxy`. Gjenoppretting av personen legger arbeidsforholdene fra bestillingene inn igjen.
