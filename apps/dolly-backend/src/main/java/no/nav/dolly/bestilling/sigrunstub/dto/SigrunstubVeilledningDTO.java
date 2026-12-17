package no.nav.dolly.bestilling.sigrunstub.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SigrunstubVeilledningDTO {

    private List<VeiledningRegel> veiledningRegel;

    public List<VeiledningRegel> getVeiledningRegel() {

        if (isNull(veiledningRegel)) {
            veiledningRegel = new ArrayList<>();
        }
        return veiledningRegel;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VeiledningRegel {

        private String tekniskNavn;
        private String kategori;
        private List<String> oppgjoerstype;
        private List<String> spesifikasjonstype;
        private LocalDate fradato;
        private LocalDate tildato;
    }
}
