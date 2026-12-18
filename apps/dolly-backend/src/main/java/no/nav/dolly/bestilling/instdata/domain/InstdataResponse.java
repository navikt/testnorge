package no.nav.dolly.bestilling.instdata.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import org.apache.commons.collections4.map.HashedMap;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstdataResponse {

    private HttpStatus status;
    private String feilmelding;

    private String personident;
    private Map<String, List<InstdataDTO>> institusjonsopphold;
    private Set<String> environments;

    public static Mono<InstdataResponse> of(WebClientError.Description description, String ident, Set<String> miljoer) {

        return Mono.just(InstdataResponse
                .builder()
                .personident(ident)
                .status(description.getStatus())
                .feilmelding(description.getMessage())
                .environments(miljoer)
                .build());
    }

    public Set<String> getEnvironments() {

        if (isNull(environments)) {
            environments = new HashSet<>();
        }
        return environments;
    }

    public Map<String, List<InstdataDTO>> getInstitusjonsopphold() {

        if (isNull(institusjonsopphold)) {
            institusjonsopphold = new HashedMap<>();
        }
        return institusjonsopphold;
    }
}
