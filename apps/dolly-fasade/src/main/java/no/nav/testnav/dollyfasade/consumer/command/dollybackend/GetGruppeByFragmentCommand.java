package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.GruppeFragment;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetGruppeByFragmentCommand implements Callable<Flux<GruppeFragment>> {

    private static final String DOLLY_NAVIGASJON_URL = "/api/v1/gruppe/soekGruppe";

    private final WebClient webClient;
    private final String fragment;
    private final String userid;
    private final String token;

    @Override
    public Flux<GruppeFragment> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_NAVIGASJON_URL)
                        .queryParam("fragment", fragment)
                        .build())
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToFlux(GruppeFragment.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}