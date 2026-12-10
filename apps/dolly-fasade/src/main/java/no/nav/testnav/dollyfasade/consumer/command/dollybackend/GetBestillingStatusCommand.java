package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetBestillingStatusCommand implements Callable<Mono<RsBestillingStatus>> {

    private static final String DOLLY_BESTILLING_STATUS_QUERY_URL = "/api/v1/bestilling/{bestillingId}";

    private final WebClient webClient;
    private final Long bestillingId;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsBestillingStatus> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BESTILLING_STATUS_QUERY_URL)
                        .build(bestillingId))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(RsBestillingStatus.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}