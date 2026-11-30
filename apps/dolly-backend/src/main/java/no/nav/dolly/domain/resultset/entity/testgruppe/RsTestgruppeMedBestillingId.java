package no.nav.dolly.domain.resultset.entity.testgruppe;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import no.nav.dolly.domain.jpa.Testident;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RsTestgruppeMedBestillingId extends RsTestgruppe {

    private List<IdentBestilling> identer;

    public List<IdentBestilling> getIdenter() {

        if (isNull(identer)) {
            identer = new ArrayList<>();
        }
        return identer;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class IdentBestilling {

        private String ident;
        private Boolean iBruk;
        private String beskrivelse;
        private List<Long> bestillingId;
        private List<RsBestillingStatus> bestillinger;
        private Testident.Master master;

        public List<Long> getBestillingId() {

            if (isNull(bestillingId)) {
                bestillingId = new ArrayList<>();
            }
            return bestillingId;
        }
    }
}
