package no.nav.testnav.apps.templatesearchservice.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollysearchservice.v1.ElasticTyper;
import no.nav.testnav.libs.dto.dollysearchservice.v1.PersonRequest;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchRequest;

import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "Søkekriterier fra Dolly-søket")
public class DollySoekRequest {

    private List<ElasticTyper> registreRequest;
    private List<String> miljoer;
    private SearchRequest.Kilde kilde;
    private PersonRequest personRequest;
}
