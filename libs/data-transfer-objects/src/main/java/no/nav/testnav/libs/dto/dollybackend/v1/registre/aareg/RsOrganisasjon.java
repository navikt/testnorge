package no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class RsOrganisasjon extends no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAktoer {

    @Schema(description = "Organisasjonsnummer, må finnes i EREG",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String orgnummer;

    @Override
    @JsonIgnore
    public String getAktoertype() {
        return "ORG";
    }
}
