package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetAllTestgrupperCommand implements Callable<Mono<RsTestgruppePage>> {

    private static final String DOLLY_BESTILLING_STATUS_QUERY_URL = "/api/v1/gruppe";

    private final WebClient webClient;
    private final Integer pageNumber;
    private final Integer pageSize;
    private final String brukerId;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsTestgruppePage> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BESTILLING_STATUS_QUERY_URL)
                        .queryParamIfPresent("pageNo", Optional.ofNullable(pageNumber))
                        .queryParamIfPresent("pageSize", Optional.ofNullable(pageSize))
                        .queryParamIfPresent("brukerId", Optional.ofNullable(brukerId))
                        .build(pageNumber))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(RsTestgruppePage.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}