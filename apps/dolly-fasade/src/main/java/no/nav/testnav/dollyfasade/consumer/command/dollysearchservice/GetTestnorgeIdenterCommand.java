package no.nav.testnav.dollyfasade.consumer.command.dollysearchservice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollysearchservice.v1.IdentdataDTO;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.Optional;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetTestnorgeIdenterCommand implements Callable<Flux<IdentdataDTO>> {

    private static final String DOLLY_SEARCH_SERVICE_URL = "/api/v1/identer";

    private final WebClient webClient;
    private final String fragment;
    private final Integer sidenummer;
    private final Integer sidestorrelse;
    private final String token;

    @Override
    public Flux<IdentdataDTO> call() {

        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_SEARCH_SERVICE_URL)
                        .queryParam("fragment", fragment)
                        .queryParamIfPresent("sidenummer", Optional.ofNullable(sidenummer))
                        .queryParamIfPresent("sidestorrelse", Optional.ofNullable(sidestorrelse))
                        .queryParam("seed", 0)
                        .build())
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .bodyToFlux(IdentdataDTO.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}