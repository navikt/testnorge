package no.nav.dolly.domain.jpa;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import org.apache.commons.lang3.builder.EqualsBuilder;
import org.apache.commons.lang3.builder.HashCodeBuilder;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("bruker")
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public class Bruker implements Serializable {

    @Id
    private Long id;

    @Version
    @Column("versjon")
    private Long versjon;

    @Column("bruker_id")
    private String brukerId;

    @Column("brukernavn")
    private String brukernavn;

    @Column("navident")
    private String navident;

    @Column("epost")
    private String epost;

    @Column("brukertype")
    private BrukerType brukertype;

    @Column("representerer_team")
    private Long representererTeam;

    @Transient
    @Builder.Default
    private Set<Team> teamMedlemskap = new HashSet<>();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;

        if (o == null || getClass() != o.getClass()) return false;

        Bruker bruker = (Bruker) o;

        return new EqualsBuilder()
                .append(id, bruker.id)
                .append(versjon, bruker.versjon)
                .append(brukerId, bruker.brukerId)
                .append(brukernavn, bruker.brukernavn)
                .append(navident, bruker.navident)
                .append(epost, bruker.epost)
                .append(brukertype, bruker.brukertype)
                .append(representererTeam, bruker.representererTeam)
                .isEquals();
    }

    @Override
    public int hashCode() {
        return new HashCodeBuilder(17, 37)
                .append(id)
                .append(versjon)
                .append(brukerId)
                .append(brukernavn)
                .append(navident)
                .append(epost)
                .append(brukertype)
                .append(representererTeam)
                .toHashCode();
    }

    @Override
    public String toString() {
        return "Bruker{" +
                "id=" + id +
                ", versjon=" + versjon +
                ", brukerId='" + brukerId + '\'' +
                ", brukernavn='" + brukernavn + '\'' +
                ", navident='" + navident + '\'' +
                ", epost='" + epost + '\'' +
                ", brukertype=" + brukertype +
                ", representererTeam='" + representererTeam + '\'' +
                '}';
    }
}
