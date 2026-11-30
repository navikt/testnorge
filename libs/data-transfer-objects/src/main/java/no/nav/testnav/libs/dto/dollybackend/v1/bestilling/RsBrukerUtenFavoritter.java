package no.nav.testnav.libs.dto.dollybackend.v1.bestilling;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.dto.dollybackend.v1.brukertype.BrukerType;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RsBrukerUtenFavoritter {

    private String brukerId;
    private String brukernavn;
    private BrukerType brukertype;
    private String epost;
}