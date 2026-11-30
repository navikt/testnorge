package no.nav.testnav.libs.dto.dollybackend.v1.registre.skattekort;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Trekktabell {

    private Trekkode trekkode;

    private String tabellnummer;
    private Float prosentsats;
    private Float antallMaanederForTrekk;
}
