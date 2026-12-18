package no.nav.dolly.bestilling.arenaforvalter.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

import static no.nav.dolly.domain.CommonKeysAndUtils.CONSUMER;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CALL_ID;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CONSUMER_ID;
import static no.nav.dolly.util.CallIdUtil.generateCallId;

@RequiredArgsConstructor
@Slf4j
public class ArenaForvalterGetMiljoeCommand implements Callable<Mono<Set<String>>> {

    private static final String ARENAFORVALTER_ENVIRONMENTS = "/arena/api/v1/miljoe";

    private final WebClient webClient;
    private final String token;

    @Override
    public Mono<Set<String>> call() {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(ARENAFORVALTER_ENVIRONMENTS)
                        .build())
                .header(HEADER_NAV_CALL_ID, generateCallId())
                .header(HEADER_NAV_CONSUMER_ID, CONSUMER)
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .bodyToMono(String[].class)
                .map(miljoer -> Arrays.stream(miljoer)
                        .collect(Collectors.toSet()))
                .doOnError(WebClientError.logTo(log))
                .onErrorResume(_ -> Mono.just(Set.of("q1", "q2")));
    }
}