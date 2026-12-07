package no.nav.testnav.libs.dto.dollybackend.v1.registre.udistub;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsUdiPeriode {

    private LocalDateTime fra;
    private LocalDateTime til;
}