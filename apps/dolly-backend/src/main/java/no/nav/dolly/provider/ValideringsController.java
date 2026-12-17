package no.nav.dolly.provider;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.bestilling.service.ValidationService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

 /**
 * @deprecated Til bruk under utvikling kun, vil bli fjernet når ferdig
 */
@Deprecated(forRemoval = true)
@RestController
@RequestMapping("/api/v1/validering")
@RequiredArgsConstructor
public class ValideringsController {

    private final ValidationService validationService;

    @PostMapping
    public Mono<Void> validerInntekter(@RequestBody RsDollyUtvidetBestilling request) {

        return validationService.validate(request);
    }
}
