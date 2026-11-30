package no.nav.testnav.dollyfasade.service;

import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.PdlForvalterConsumer;
import no.nav.testnav.dollyfasade.utility.ProdlikeIdentUtility;
import no.nav.testnav.libs.dto.pdlforvalter.v1.AvailibilityResponseDTO;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IdentEksistensService {

    private final PdlForvalterConsumer pdlForvalterConsumer;

    public Flux<AvailibilityResponseDTO> getAvailSyntetisk(List<String> identer) {

        return pdlForvalterConsumer.getAvailability(identer)
                .map(testident -> {
                    if (ProdlikeIdentUtility.isProdlikeIdent(testident.getIdent())){
                        testident.setStatus("Prodlik ident støttes ikke");
                        testident.setAvailable(false);
                    }
                    return testident;
                });
    }
}
