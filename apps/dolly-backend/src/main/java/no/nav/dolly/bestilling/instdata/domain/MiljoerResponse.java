package no.nav.dolly.bestilling.instdata.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MiljoerResponse {

    private Set<String> institusjonsoppholdEnvironments;
    private Set<String> kdiEnvironments;

    public Set<String> getInstitusjonsoppholdEnvironments() {

        if (isNull(institusjonsoppholdEnvironments)) {
            institusjonsoppholdEnvironments = new HashSet<>();
        }
        return institusjonsoppholdEnvironments;
    }

    public Set<String> getKdiEnvironments() {

        if (isNull(kdiEnvironments)) {
            kdiEnvironments = new HashSet<>();
        }
        return kdiEnvironments;
    }
}
