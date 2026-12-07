package no.nav.dolly.domain.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestidentDTO {

    private String ident;
    private Identmaster master;

    @JsonIgnore
    public boolean isPdl() {
        return getMaster() == Identmaster.PDL;
    }

    @JsonIgnore
    public boolean isPdlf() {
        return getMaster() == Identmaster.PDLF;
    }
}
