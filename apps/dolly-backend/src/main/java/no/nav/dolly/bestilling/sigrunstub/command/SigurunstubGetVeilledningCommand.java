package no.nav.dolly.bestilling.sigrunstub.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubVeilledningDTO;
import no.nav.dolly.util.RequestHeaderUtil;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.Callable;

import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CALL_ID;

@RequiredArgsConstructor
@Slf4j
public class SigurunstubGetVeilledningCommand implements Callable<Mono<SigrunstubVeilledningDTO>> {

    private static final String VEILLEDNING_URL = "/api/v2/summertskattegrunnlag/veiledning";

    private final WebClient webClient;
    private final String token;

    @Override
    public Mono<SigrunstubVeilledningDTO> call() {
        return webClient
                .get()
                .uri(uriBuilder ->
                        uriBuilder.path(VEILLEDNING_URL).build())
                .header(HEADER_NAV_CALL_ID, RequestHeaderUtil.getNavCallId())
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .bodyToMono(SigrunstubVeilledningDTO.class)
                .doOnError(WebClientError.logTo(log))
                .retryWhen(WebClientError.is5xxException());
    }
}