package no.nav.testnav.dollyfasade.consumer.command.dollybackend;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Optional;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetPaginertTestgruppeCommand implements Callable<Mono<RsTestgruppeMedBestillingId>> {

    private static final String DOLLY_BESTILLING_STATUS_QUERY_URL = "/api/v1/gruppe/{gruppeId}/page/{pageNo}";

    private final WebClient webClient;
    private final Long gruppeId;
    private final Integer pageNumber;
    private final Integer pageSize;
    private final String sortKolonne;
    private final String sortRetning;
    private final String userid;
    private final String token;

    @Override
    public Mono<RsTestgruppeMedBestillingId> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(DOLLY_BESTILLING_STATUS_QUERY_URL)
                        .queryParam("pageSize", pageSize)
                        .queryParamIfPresent("sortKolonne", Optional.ofNullable(sortKolonne))
                        .queryParamIfPresent("sortRetning", Optional.ofNullable(sortRetning))
                        .build(gruppeId, pageNumber))
                .headers(WebClientHeader.bearer(token))
                .headers(WebClientHeader.userid(userid))
                .retrieve()
                .bodyToMono(RsTestgruppeMedBestillingId.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}