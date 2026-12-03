package no.nav.testnav.libs.dto.dollysearchservice.v1;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Kategori {

    private String type;
    private String beskrivelse;
}