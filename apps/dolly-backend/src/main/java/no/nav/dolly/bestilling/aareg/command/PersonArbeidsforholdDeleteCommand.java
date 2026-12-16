package no.nav.dolly.bestilling.aareg.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.util.CallIdUtil;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CALL_ID;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_PERSON_IDENT;

@RequiredArgsConstructor
@Slf4j
public class PersonArbeidsforholdDeleteCommand implements Callable<Mono<Void>> {

    private static final String AAREGDATA_URL = "/aareg/{miljoe}/api/v1/arbeidsforhold/arbeidstaker";

    private final WebClient webClient;
    private final String miljoe;
    private final String ident;
    private final String token;

    @Override
    public Mono<Void> call() {
        return webClient.delete()
                .uri(uriBuilder -> uriBuilder.path(AAREGDATA_URL).build(miljoe))
                .header(HEADER_NAV_CALL_ID, CallIdUtil.generateCallId())
                .header(HEADER_NAV_PERSON_IDENT, ident)
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .bodyToMono(Void.class)
                .doOnError(WebClientError.logTo(log))
                .retryWhen(WebClientError.is5xxException())
                .onErrorResume(error -> Mono.empty());
    }
}
