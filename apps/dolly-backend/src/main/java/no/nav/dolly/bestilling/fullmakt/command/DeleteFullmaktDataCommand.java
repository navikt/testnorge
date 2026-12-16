package no.nav.dolly.bestilling.fullmakt.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.util.RequestHeaderUtil;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

import static no.nav.dolly.domain.CommonKeysAndUtils.CONSUMER;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CALL_ID;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CONSUMER_ID;

@Slf4j
@RequiredArgsConstructor
public class DeleteFullmaktDataCommand implements Callable<Mono<HttpStatusCode>> {

    private static final String DELETE_FULLMAKT_URL = "/fullmakt/api/v2/ekstern/fullmakt/{fullmaktUuid}";

    private final WebClient webClient;
    private final String ident;
    private final String fullmaktUuid;
    private final String token;

    public Mono<HttpStatusCode> call() {
        return webClient
                .delete()
                .uri(uriBuilder -> uriBuilder
                        .path(DELETE_FULLMAKT_URL)
                        .build(fullmaktUuid))
                .header(HEADER_NAV_CALL_ID, RequestHeaderUtil.getNavCallId())
                .header(HEADER_NAV_CONSUMER_ID, CONSUMER)
                .header("fnr", ident)
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .toBodilessEntity()
                .map(ResponseEntity::getStatusCode)
                .doOnError(WebClientError.logTo(log))
                .onErrorResume(_ -> Mono.empty());
    }
}
