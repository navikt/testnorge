package no.nav.dolly.domain.resultset.arenaforvalter;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.arena.ArenaKvalifiseringsgruppe;

import java.time.LocalDate;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ArenaNyBruker {

    private String personident;
    private String miljoe;
    private LocalDate aktiveringsDato;
    private ArenaKvalifiseringsgruppe kvalifiseringsgruppe;
    private ArenaBrukerUtenServicebehov utenServicebehov;
    private Boolean automatiskInnsendingAvMeldekort;
    private List<ArenaAap115> aap115;
    private List<ArenaAap> aap;

    @JsonIgnore
    public boolean hasKvalifiseringsgruppe() {
        return nonNull(kvalifiseringsgruppe);
    }

    @JsonIgnore
    public boolean hasServicebehov() {
        return isNull(utenServicebehov);
    }
}
