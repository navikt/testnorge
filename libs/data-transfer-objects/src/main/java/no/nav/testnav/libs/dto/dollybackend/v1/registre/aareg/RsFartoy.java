package no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsFartoy {

    private String skipsregister;
    private String skipstype;
    private String fartsomraade;
}
