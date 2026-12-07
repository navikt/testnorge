package no.nav.dolly.domain.resultset.entity.testident;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class RsTestident {

    private String ident;
    private Boolean iBruk;
    private String beskrivelse;
    private List<Long> bestillingId;
    private Identmaster master;
}
