package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.arbeidsadgang.RsUdiArbeidsadgang;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub.opphold.RsUdiOppholdStatus;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RsUdiPerson {

    private RsUdiArbeidsadgang arbeidsadgang;
    private RsUdiOppholdStatus oppholdStatus;
    private Boolean avgjoerelseUavklart;
    private Boolean harOppholdsTillatelse;
    private Boolean flyktning;
    private String soeknadOmBeskyttelseUnderBehandling;
    private LocalDateTime soknadDato;
}
