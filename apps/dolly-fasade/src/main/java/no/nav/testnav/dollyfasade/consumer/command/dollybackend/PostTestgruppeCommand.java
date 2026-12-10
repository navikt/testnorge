package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class PostTestgruppeCommand implements Callable<Mono<RsTestgruppe>> {

    private static final String DOLLY_BACKEND_GRUPPE_URL = "/api/v1/gruppe";

    private final WebClient webClient;
    private final RsOpprettEndreTestgruppe request;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsTestgruppe> call() {
        return webClient
                .post()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BACKEND_GRUPPE_URL)
                        .build())
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .bodyValue(request)
                .retrieve()
                .bodyToMono(RsTestgruppe.class)
                .doOnError(WebClientError.logTo(log));
    }
}