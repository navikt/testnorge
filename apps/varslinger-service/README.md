---
layout: default
title: Varslinger service
parent: Applikasjoner
---

# Varslinger-service

Tjenesten håndterer varslinger, infostriper og nyheter i Dolly.

## Infostriper

Infostriper brukes til å informere brukere om planlagt (eller plutselig) nedetid, ustabilitet som rammer dolly eller
andre ting som kan være nyttig for brukere å vite.
En infostripe har tittel, meldingstekst, type (INFO, WARNING, ERROR) og kan ha en fra- og til-dato.
Dolly-frontend kaller `/testnav-varslinger-service/api/v1/infostripe` via gatewayen.
Innloggede brukere kan hente gjeldende infostriper med `GET`. Bruk `inkluderFremtidige=true` for å hente planlagte
infostriper i tillegg.
`POST`, `PUT /{id}` og `DELETE /{id}` krever et brukertoken fra Entra med Dolly-admin-gruppen (`DOLLY_ADMIN_GROUP`).

## Nyheter

Nyheter forteller om ny funksjonalitet og andre endringer i Dolly. En nyhet har tittel, kort beskrivelse og
meldingstekst. Innloggede brukere kan hente alle nyheter med `GET /api/v1/nyhet` eller den siste med
`GET /api/v1/nyhet/siste`.

Oppretting, redigering og sletting krever samme Dolly-admin-tilgang som for infostriper.

## Varslinger

Selve "varsling" delen av appen er legacy og brukes bare til å informere nye brukere om terms of service. Om nye skal
tas i bruk så kan de ha en fra- og til-dato. `PUT /api/v1/varslinger` oppretter eller oppdaterer en varsling, og
`DELETE /api/v1/varslinger/{varslingId}` sletter den. Sletting av en ukjent ID gir `404`.

## Lokal kjøring

* [Generelt.](../../docs/modules/ROOT/pages/local/local_general.adoc)
* [Secret Manager.](../../docs/modules/ROOT/pages/local/local_secretmanager.adoc)
