package no.nav.dolly.domain.resultset.entity.testident;

import lombok.Builder;
import lombok.Data;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;

@Data
@Builder
public class RsWhereAmI {

    private RsTestgruppe gruppe;
    private String identHovedperson;
    private String identNavigerTil;
    private Long bestillingNavigerTil;
    private Integer sidetall;
}
