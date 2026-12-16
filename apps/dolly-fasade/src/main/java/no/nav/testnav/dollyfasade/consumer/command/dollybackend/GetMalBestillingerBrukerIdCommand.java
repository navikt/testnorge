package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestilling;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetMalBestillingerBrukerIdCommand implements Callable<Flux<RsMalBestilling>> {

    private static final String DOLLY_MAL_BESTILLING_BRUKER_ID_URL = "/api/v1/malbestilling/brukerId/{brukerId}";

    private final WebClient webClient;
    private final String brukerId;
    private final String userid;
    private final String token;

    @Override
    public Flux<RsMalBestilling> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_MAL_BESTILLING_BRUKER_ID_URL)
                        .build(brukerId))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToFlux(RsMalBestilling.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}