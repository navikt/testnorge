package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.navigering.RsWhereAmI;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

import static java.util.Optional.ofNullable;

@Slf4j
@RequiredArgsConstructor
public class GetNavigerTilPersonCommand implements Callable<Mono<RsWhereAmI>> {

    private static final String DOLLY_NAVIGASJON_URL = "/api/v1/ident/naviger/{ident}";

    private final WebClient webClient;
    private final String ident;
    private final Integer pageSize;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsWhereAmI> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_NAVIGASJON_URL)
                        .queryParamIfPresent("pageSize", ofNullable(pageSize))
                        .build(ident))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(RsWhereAmI.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}