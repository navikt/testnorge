package no.nav.testnav.libs.dto.dollybackend.v1.registre.nomdata;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsNomData {

    private LocalDateTime startDato;
    private LocalDateTime sluttDato;
}
