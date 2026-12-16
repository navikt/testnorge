package no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Schema(name = "Kjoeretoey")
@Data
@SuperBuilder
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class Kjoeretoey extends Spesifisering {

    private String aarForFoerstegangsregistrering;
    private Long antattMarkedsverdi;
    private Long antattVerdiSomNytt;
    private Long beloep;
    private Double eierandel;
    private String fabrikatnavn;
    private Long formuesverdi;
    private Long formuesverdiForFormuesandel;
    private String registreringsnummer;

    @Override
    @JsonIgnore
    public String getType() {
        return "Kjoeretoey";
    }
}