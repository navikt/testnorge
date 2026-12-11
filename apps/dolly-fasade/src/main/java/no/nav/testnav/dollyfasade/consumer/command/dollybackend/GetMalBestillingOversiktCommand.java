package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestillingSimple;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetMalBestillingOversiktCommand implements Callable<Mono<RsMalBestillingSimple>> {

    private static final String DOLLY_MAL_BESTILLING_OVERSIKT_URL = "/api/v1/malbestilling/oversikt";

    private final WebClient webClient;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsMalBestillingSimple> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_MAL_BESTILLING_OVERSIKT_URL)
                        .build())
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(RsMalBestillingSimple.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}