package no.nav.testnav.apps.templatesearchservice.domain;

import java.util.List;

public record SoekMalOversiktResponse(
        List<SoekMalBrukerResponse> brukereMedMaler
) {
}
