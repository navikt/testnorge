package no.nav.testnav.libs.dto.dollybackend.v1;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RsDollyBestillingRequest extends RsDollyUtvidetBestilling {

    @Schema(description = "Antall testpersoner som bestilles")
    @JsonSetter(nulls = Nulls.SKIP)
    private Integer antall;

    @JsonIgnore
    private String feil;
}