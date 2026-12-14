package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

import static java.util.Objects.nonNull;

@Slf4j
@RequiredArgsConstructor
public class PostGjenopprettBestillingCommand implements Callable<Mono<RsBestillingStatus>> {

    private static final String DOLLY_BACKEND_GJENOPPRETT_URL = "/api/v1/bestilling/gjenopprett/{bestillingId}";

    private final WebClient webClient;
    private final Long bestillingId;
    private final List<String> miljoer;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsBestillingStatus> call() {
        return webClient
                .post()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BACKEND_GJENOPPRETT_URL)
                        .queryParamIfPresent("miljoer", Optional.ofNullable(nonNull(miljoer) ?
                                String.join(",", miljoer) : null))
                        .build(bestillingId))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(RsBestillingStatus.class)
                .doOnError(WebClientError.logTo(log));
    }
}