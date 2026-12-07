package no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class RsInntekter {

    @Schema(description = "Liste av år-måneder som inntektsinformasjon er gyldig for",
            example = "[\"2022-01\", \"2022-02\", \"2022-03\"]",
            type = "List<String>")
    private List<YearMonth> perioder;

    @Schema(description = "Organisasjonsnummer/norskIdent",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String opplysningspliktig;

    @Schema(description = "Organisasjonsnummer/norskIdent",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String virksomhet;

    private List<RsInntekt> inntektsliste;

    private List<Fradrag> fradragsliste;

    private List<Forskuddstrekk> forskuddstrekksliste;

    private LocalDateTime rapporteringsdato;

    private Integer versjon;

    public List<YearMonth> getPerioder() {
        if (isNull(perioder)) {
            perioder = new ArrayList<>();
        }
        return perioder;
    }

    public List<RsInntekt> getInntektsliste() {
        if (isNull(inntektsliste)) {
            inntektsliste = new ArrayList<>();
        }
        return inntektsliste;
    }

    public List<Fradrag> getFradragsliste() {
        if (isNull(fradragsliste)) {
            fradragsliste = new ArrayList<>();
        }
        return fradragsliste;
    }

    public List<Forskuddstrekk> getForskuddstrekksliste() {
        if (isNull(forskuddstrekksliste)) {
            forskuddstrekksliste = new ArrayList<>();
        }
        return forskuddstrekksliste;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Fradrag {

        private Double beloep;

        @Schema(description = "Gyldige verdier finnes i kodeverket 'Fradragbeskrivelse'")
        private String beskrivelse;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Forskuddstrekk {

        private Double beloep;

        @Schema(description = "Gyldige verdier finnes i kodeverket 'Forskuddstrekkbeskrivelse'")
        private String beskrivelse;
    }
}