package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class DeleteTestgruppeCommand implements Callable<Mono<Void>> {

    private static final String DOLLY_BACKEND_GRUPPE_URL = "/api/v1/gruppe/{gruppeId}";

    private final WebClient webClient;
    private final Long gruppeId;
    private final String userid;
    private final String token;

    @Override
    public Mono<Void> call() {
        return webClient
                .delete()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BACKEND_GRUPPE_URL)
                        .build(gruppeId))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(Void.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}