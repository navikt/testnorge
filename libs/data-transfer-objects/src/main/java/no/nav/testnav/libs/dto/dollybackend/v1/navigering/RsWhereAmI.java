package no.nav.testnav.libs.dto.dollybackend.v1.navigering;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsWhereAmI {

    private RsTestgruppe gruppe;
    private String identHovedperson;
    private String identNavigerTil;
    private Long bestillingNavigerTil;
    private Integer sidetall;
}