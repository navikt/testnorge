package no.nav.testnav.libs.dto.dollybackend.v1;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.isNull;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RsDollyImportFraPdlRequest extends RsDollyBestilling {

    @Schema(
            description = "Liste av identer som skal importeres")
    private List<String> identer;

    public List<String> getIdenter() {

        if (isNull(identer)) {
            identer = new ArrayList<>();
        }
        return identer;
    }
}
