package no.nav.dolly.bestilling.inntektstub.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class InntektstubValideringCommand implements Callable<Mono<Map<String, List<String>>>> {

    private static final String INNTEKTER_URL = "/inntektstub/api/v2/valider";

    private final WebClient webClient;
    private final ValideringRequest request;
    private final String token;

    @Override
    public Mono<Map<String, List<String>>> call() {
        return webClient
                .post()
                .uri(uriBuilder -> uriBuilder
                        .path(INNTEKTER_URL)
                        .build())
                .headers(WebClientHeader.bearer(token))
                .bodyValue(request)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, List<String>>>() {})
                .switchIfEmpty(Mono.error(new IllegalStateException("Inntektstub returnerte et tomt svar ved validering.")))
                .retryWhen(WebClientError.is5xxException())
                .doOnError(throwable -> log.error("Validering mot Inntektstub feilet.", throwable));
    }
}