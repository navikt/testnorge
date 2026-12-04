package no.nav.testnav.dollyfasade.consumer;

import no.nav.testnav.dollyfasade.config.Consumers;
import no.nav.testnav.dollyfasade.consumer.command.dollysearchservice.GetTestnorgeIdenterCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollysearchservice.GetTyperCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollysearchservice.PostSearchCommand;
import no.nav.testnav.libs.dto.dollysearchservice.v1.ElasticTyper;
import no.nav.testnav.libs.dto.dollysearchservice.v1.IdentdataDTO;
import no.nav.testnav.libs.dto.dollysearchservice.v1.Kategori;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchRequest;
import no.nav.testnav.libs.dto.dollysearchservice.v1.SearchResponse;
import no.nav.testnav.libs.reactivesecurity.exchange.TokenExchange;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
public class DollySearchConsumer {

    private final WebClient webClient;
    private final TokenExchange tokenService;
    private final ServerProperties serverProperties;

    public DollySearchConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            WebClient webClient) {

        this.tokenService = tokenService;
        serverProperties = consumers.getDollySearchService();
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .build();
    }

    public Flux<Kategori> getTyper() {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetTyperCommand(webClient, token.getTokenValue()).call());
    }

    public Mono<SearchResponse> search(List<ElasticTyper> registreRequest, SearchRequest request) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostSearchCommand(webClient, registreRequest, request, token.getTokenValue()).call());
    }

    public Flux<IdentdataDTO> getTestnorgeIdenterFragment(String fragment, Integer sidenummer, Integer sidestorrelse) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetTestnorgeIdenterCommand(webClient, fragment, sidenummer, sidestorrelse, token.getTokenValue()).call());
    }
}
