package no.nav.dolly.domain.resultset.entity.testgruppe;

import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;

public record RsIdentMaster(
        String ident,
        Identmaster master
) {
}
