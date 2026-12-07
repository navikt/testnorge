package no.nav.dolly.domain.resultset.dolly;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Tags;
import no.nav.dolly.util.TestnorgeIdentUtility;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DollyPerson {

    private String ident;

    private List<Tags> tags;
    private Identmaster master;
    private boolean isOrdre;

    private boolean isOpprett;
    private boolean isLeggTil;

    public boolean isOpprettEndre() {
        return isOpprett || isLeggTil;
    }

    public List<Tags> getTags() {
        if (isNull(tags)) {
            tags = new ArrayList<>();
        }
        return tags;
    }

    public boolean isTestnorgeIdent() {
        return TestnorgeIdentUtility.isTestnorgeIdent(ident);
    }

    public boolean isSalesForce() {

        return getTags().contains(Tags.SALESFORCE);
    }
}
