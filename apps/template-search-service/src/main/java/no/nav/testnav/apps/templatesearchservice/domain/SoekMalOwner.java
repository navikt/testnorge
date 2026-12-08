package no.nav.testnav.apps.templatesearchservice.domain;

public record SoekMalOwner(
        String brukerId,
        String brukernavn,
        SoekMalBrukerType brukertype
) {
}
