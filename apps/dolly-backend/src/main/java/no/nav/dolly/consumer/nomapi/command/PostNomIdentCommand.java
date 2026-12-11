package no.nav.dolly.consumer.nomapi.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.consumer.nomapi.dto.GraphQLRequest;
import no.nav.dolly.consumer.nomapi.dto.NomApiDTO;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@RequiredArgsConstructor
@Slf4j
public class PostNomIdentCommand implements Callable<Mono<NomApiDTO>> {

    private static final String GRAPHQL_URL = "/graphql";

    private final WebClient webClient;
    private final GraphQLRequest request;
    private final String token;

    @Override
    public Mono<NomApiDTO> call() {
        return webClient
                .post()
                .uri(uriBuilder -> uriBuilder
                        .path(GRAPHQL_URL)
                        .build())
                .headers(WebClientHeader.bearer(token))
                .bodyValue(request)
                .retrieve()
                .bodyToMono(NomApiDTO.class)
                .doOnError(WebClientError.logTo(log))
                .retryWhen(WebClientError.is5xxException());
    }
}
