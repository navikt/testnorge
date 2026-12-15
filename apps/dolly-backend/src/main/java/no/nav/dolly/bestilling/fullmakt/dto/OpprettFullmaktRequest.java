package no.nav.dolly.bestilling.fullmakt.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.fullmakt.RsFullmakt;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpprettFullmaktRequest {

    private String fullmektigFnr;
    private String fullmektigNavn;
    private List<RsFullmakt.Omraade> omraade;
    private LocalDate gyldigFraOgMed;
    private LocalDate gyldigTilOgMed;

    public static OpprettFullmaktRequest from(RsFullmakt fullmakt) {

        return OpprettFullmaktRequest.builder()
                .fullmektigFnr(fullmakt.getFullmektig())
                .fullmektigNavn(fullmakt.getFullmektigsNavn())
                .omraade(fullmakt.getOmraade())
                .gyldigFraOgMed(toLocalDate(fullmakt.getGyldigFraOgMed()))
                .gyldigTilOgMed(toLocalDate(fullmakt.getGyldigTilOgMed()))
                .build();
    }

    private static LocalDate toLocalDate(LocalDateTime dateTime) {

        return isNull(dateTime) ? null : dateTime.toLocalDate();
    }
}
