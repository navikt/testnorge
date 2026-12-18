package no.nav.dolly.bestilling.organisasjonforvalter.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.OrganisasjonFraMiljoeDTO;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.concurrent.Callable;

@RequiredArgsConstructor
@Slf4j
public class GetOrganisasjonFraMiljoeCommand implements Callable<Flux<Map<String,OrganisasjonFraMiljoeDTO>>> {

    private static final String ORGANISASJON_FORVALTER_URL = "/api/v2/organisasjoner/framiljoe";

    private final WebClient webClient;
    private final String orgnummer;
    private final String token;

    @Override
    public Flux<Map<String, OrganisasjonFraMiljoeDTO>> call() {

        return webClient
                .get()
                .uri(uriBuilder ->
                        uriBuilder.path(ORGANISASJON_FORVALTER_URL)
                                .queryParam("orgnummer", orgnummer)
                                .build())
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<Map<String, OrganisasjonFraMiljoeDTO>>() {})
                .doOnError(WebClientError.logTo(log))
                .retryWhen(WebClientError.is5xxException());
    }
}