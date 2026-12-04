package no.nav.testnav.dollyfasade.consumer.command.pdlforvalter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.pdlforvalter.v1.PersonIDDTO;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.util.Optional;
import java.util.concurrent.Callable;

@Slf4j
@RequiredArgsConstructor
public class GetPersonFragmentCommand implements Callable<Flux<PersonIDDTO>> {

    private static final String PERSON_SERVICE_URL = "/api/v1/identiteter";

    private final WebClient webClient;
    private final String fragment;
    private final Integer sidenummer;
    private final Integer sidestorrelse;
    private final String token;

    @Override
    public Flux<PersonIDDTO> call() {

        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path(PERSON_SERVICE_URL)
                        .queryParam("fragment", fragment)
                        .queryParamIfPresent("sidenummer", Optional.ofNullable(sidenummer))
                        .queryParamIfPresent("sidestorrelse", Optional.ofNullable(sidestorrelse))
                        .build())
                .headers(WebClientHeader.bearer(token))
                .retrieve()
                .bodyToFlux(PersonIDDTO.class)
                .retryWhen(WebClientError.is5xxException())
                .doOnError(WebClientError.logTo(log));
    }
}
