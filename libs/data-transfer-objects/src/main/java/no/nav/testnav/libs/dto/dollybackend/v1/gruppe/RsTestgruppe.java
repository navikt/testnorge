package no.nav.testnav.libs.dto.dollybackend.v1.gruppe;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.RsBrukerUtenFavoritter;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Tags;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsTestgruppe {
    private Long id;
    private String navn;
    private String hensikt;
    private RsBrukerUtenFavoritter opprettetAv;
    private RsBrukerUtenFavoritter sistEndretAv;
    private List<Tags> tags;

    private LocalDate datoEndret;

    private Integer antallIdenter;
    private Integer antallBestillinger;
    private Integer antallIBruk;

    private Boolean erEierAvGruppe;
    private Boolean erLaast;
    private String laastBeskrivelse;
}
