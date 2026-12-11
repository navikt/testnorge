package no.nav.testnav.libs.dto.dollybackend.v1.registre.henvendelse;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsHenvendelse {

    private List<Melding> meldinger ;
    private List<Samtalereferat> samtalereferater;

    public List<Samtalereferat> getSamtalereferater() {

        if (isNull(samtalereferater)) {
            samtalereferater = new ArrayList<>();
        }
        return samtalereferater;
    }

    public List<Melding> getMeldinger() {

        if (isNull(meldinger)) {
            meldinger = new ArrayList<>();
        }
        return meldinger;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    @ToString(callSuper = true)
    @SuperBuilder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Melding extends Samtalereferat{

        @Schema(description = "Indikerer om meldingen skal tildeles meg")
        private Boolean tildelMeg;
    }

    @Data
    @SuperBuilder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Samtalereferat {

        @Schema(description = "Verdi fra /henvendelse/kodeverk/temagrupper")
        private String temagruppe;
        @Schema(description = "Verdi fra sentralt kodeverk tema")
        private String tema;
        @Schema(description = "Verdi fra norg2-enhet; hvis tom setter backend denne basert på personens adresse")
        private String enhet;
        @Schema(description = "Meldingstekst")
        private String fritekst;

        @Schema(description = "Referanse når dette er fortsettelse av en tidligere melding")
        private String kjedeId;

        private String meldingsId;
    }
}
