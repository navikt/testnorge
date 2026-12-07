package no.nav.testnav.dollyfasade.consumer.command.dollysearchservice;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollysearchservice.v1.ElasticTyper;
import no.nav.testnav.libs.dto.dollysearchservice.v1.Kategori;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchRequest;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchResponse;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class PostSearchCommand implements Callable<Mono<SearchResponse>> {

    private static final String DOLLY_SEARCH_SERVICE_URL = "/api/v1/personer";

    private final WebClient webClient;
    private final List<ElasticTyper> registreRequest;
    private final SearchRequest request;
    private final String token;

    @Override
    public Mono<SearchResponse> call() {
        return webClient
                .post()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_SEARCH_SERVICE_URL)
                        .queryParamIfPresent("registreRequest", Optional.ofNullable(registreRequest))
                        .build())
                .headers(WebClientHeader.bearer(token))
                .bodyValue(request)
                .retrieve()
                .bodyToMono(SearchResponse.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}