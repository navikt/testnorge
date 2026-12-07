package no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsArbeidsavtale {

    private Integer antallKonverterteTimer;

    @Schema(description = "Gyldige verdier finnes i kodeverk 'Arbeidstidsordninger'",
            type = "String",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String arbeidstidsordning;

    private Double avtaltArbeidstimerPerUke;

    private String avloenningstype;

    @Schema(type = "LocalDateTime")
    private LocalDateTime endringsdatoStillingsprosent;

    private LocalDateTime sisteLoennsendringsdato;

    private Double stillingsprosent;

    @Schema(description = "Gyldige verdier finnes i kodeverk 'Yrker'",
            type = "String",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String yrke;

    @Schema(description = "Gyldige verdier finnes i kodeverk 'AnsettelsesformAaareg'",
            type = "String")
    private String ansettelsesform;

    @Schema(type = "LocalDateTime")
    private LocalDateTime endringsdatoLoenn;
}
