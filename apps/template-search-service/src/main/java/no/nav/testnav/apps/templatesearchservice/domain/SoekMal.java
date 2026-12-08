package no.nav.testnav.apps.templatesearchservice.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("soek_mal")
public class SoekMal {

    @Id
    @Column("id")
    private Long id;

    @Column("mal_navn")
    private String malNavn;

    @Column("soek_type")
    private SoekType soekType;

    @Column("soek_kriterier")
    private String soekKriterier;

    @Column("bruker_id")
    private String brukerId;

    @Column("brukernavn")
    private String brukernavn;

    @Column("brukertype")
    private SoekMalBrukerType brukertype;

    @Column("opprettet")
    private Instant opprettet;

    @Column("sist_oppdatert")
    private Instant sistOppdatert;
}
