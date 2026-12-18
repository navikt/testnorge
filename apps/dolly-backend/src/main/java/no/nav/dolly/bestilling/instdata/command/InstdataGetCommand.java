package no.nav.dolly.bestilling.instdata.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.instdata.domain.InstdataDTO;
import no.nav.dolly.bestilling.instdata.domain.InstdataRequest;
import no.nav.dolly.bestilling.instdata.domain.InstdataResponse;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class InstdataGetCommand implements Callable<Mono<InstdataResponse>> {

    private static final String INSTDATA_URL = "/inst/api/v1/institusjonsopphold/person/soek";

    private final WebClient webClient;
    private final String ident;
    private final String miljoe;
    private final String token;

    @Override
    public Mono<InstdataResponse> call() {
        return webClient
                .post()
                .uri(builder -> builder.path(INSTDATA_URL)
                        .build())
                .header(HttpHeaders.ACCEPT, "application/json")
                .headers(WebClientHeader.bearer(token))
                .bodyValue(InstdataRequest.builder()
                        .personident(ident)
                        .environments(Set.of(miljoe))
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, List<InstdataDTO>>>() {
                })
                .map(resultat -> InstdataResponse.builder()
                        .status(HttpStatus.OK)
                        .personident(ident)
                        .environments(Set.of(miljoe))
                        .institusjonsopphold(resultat)
                        .build())
                .doOnError(error -> log.error("Henting av institusjonsopphold feilet", error))
                .retryWhen(WebClientError.is5xxException())
                .onErrorResume(throwable -> InstdataResponse.of(WebClientError.describe(throwable),
                        ident, Set.of(miljoe)));
    }
}