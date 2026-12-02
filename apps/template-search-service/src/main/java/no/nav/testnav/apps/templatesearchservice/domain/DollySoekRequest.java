package no.nav.testnav.apps.templatesearchservice.domain;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "Søkekriterier fra Dolly-søket")
public class DollySoekRequest {

    @Schema(description = "Fagsystemer det søkes i, verdier fra ElasticTyper i dolly-search-service")
    private List<String> registreRequest;
    private List<String> miljoer;
    @Schema(description = "DOLLY eller TESTNORGE")
    private String kilde;
    private PersonRequest personRequest;

    @Data
    @NoArgsConstructor
    public static class PersonRequest {

        private String identtype;
        private String kjoenn;
        private Integer alderFom;
        private Integer alderTom;
        private String sivilstand;
        private Boolean erLevende;
        private Boolean erDoed;
        private Boolean harBarn;
        private Boolean harForeldre;
        private Boolean harDoedfoedtBarn;
        private Boolean harForeldreAnsvar;
        private Boolean harVerge;
        private Boolean harInnflytting;
        private Boolean harUtflytting;
        private Boolean harKontaktinformasjonForDoedsbo;
        private Boolean harUtenlandskIdentifikasjonsnummer;
        private Boolean harFalskIdentitet;
        private Boolean harTilrettelagtKommunikasjon;
        private Boolean harSikkerhetstiltak;
        private Boolean harOpphold;
        @Schema(description = "Landkode")
        private String statsborgerskap;
        private String personStatus;
        private Boolean harNyIdentitet;
        private Integer antallStatsborgerskap;
        private Integer antallRelasjoner;
        private Adresse adresse;
    }

    @Data
    @NoArgsConstructor
    public static class Adresse {

        private String addressebeskyttelse;
        private String kommunenummer;
        private String postnummer;
        private String bydelsnummer;
        private Boolean harBydelsnummer;
        private Boolean harUtenlandsadresse;
        private Boolean harMatrikkeladresse;
        private Boolean harUkjentAdresse;
        private Boolean harDeltBosted;
        private Boolean harBostedsadresse;
        private Boolean harKontaktadresse;
        private Boolean harOppholdsadresse;
        private Adressehistorikk adressehistorikk;
    }

    @Data
    @NoArgsConstructor
    public static class Adressehistorikk {

        private Integer antallBostedsadresser;
        private Integer antallKontaktadresser;
        private Integer antallOppholdsadresser;
    }
}
