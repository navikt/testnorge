package no.nav.testnav.dollyfasade.consumers.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class PostBestillingFraIdenterCommand implements Callable<Mono<RsBestillingStatus>> {

    private static final String DOLLY_BACKEND_BESTILLING_URL = "/api/v1/gruppe/{gruppeId}/bestilling/fraidenter";

    private final WebClient webClient;
    private final Long gruppeId;
    private final RsDollyBestillingFraIdenterRequest bestillingRequest;
    private final String token;

    @Override
    public Mono<RsBestillingStatus> call() {
        return webClient
                .post()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BACKEND_BESTILLING_URL)
                        .build(gruppeId))
                .headers(WebClientHeader.bearer(token))
                .bodyValue(bestillingRequest)
                .retrieve()
                .bodyToMono(RsBestillingStatus.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}