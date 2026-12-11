package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingLeggTilPaaGruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class PutLeggTilEndreGruppeCommand implements Callable<Mono<RsBestillingStatus>> {

    private static final String DOLLY_BACKEND_LEGGTILENDRE_URL = "/api/v1/gruppe/{gruppeId}/leggtilpaagruppe";

    private final WebClient webClient;
    private final Long gruppeId;
    private final RsDollyBestillingLeggTilPaaGruppe request;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsBestillingStatus> call() {
        return webClient
                .put()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BACKEND_LEGGTILENDRE_URL)
                        .build(gruppeId))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .bodyValue(request)
                .retrieve()
                .bodyToMono(RsBestillingStatus.class)
                .doOnError(WebClientError.logTo(log));
    }
}