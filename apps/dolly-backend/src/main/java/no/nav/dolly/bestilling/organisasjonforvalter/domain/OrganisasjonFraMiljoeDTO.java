package no.nav.dolly.bestilling.organisasjonforvalter.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrganisasjonFraMiljoeDTO {

    private String organisasjonsnummer;
    private String enhetstype;
    private String organisasjonsnavn;
    private List<Adresse> adresser;

    public List<Adresse> getAdresser() {

        if (isNull(adresser)) {
            adresser = new ArrayList<>();
        }
        return adresser;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Adresse {

        private String adressetype;
        private List<String> adresselinjer;
        private String postnr;
        private String poststed;
        private String kommunenr;
        private String landkode;
        private String vegadresseId;

        public List<String> getAdresselinjer() {

            if (isNull(adresselinjer)) {
                adresselinjer = new ArrayList<>();
            }
            return adresselinjer;
        }
    }
}
