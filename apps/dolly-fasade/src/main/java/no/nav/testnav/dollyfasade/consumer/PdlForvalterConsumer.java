package no.nav.testnav.dollyfasade.consumer;

import no.nav.testnav.dollyfasade.config.Consumers;
import no.nav.testnav.dollyfasade.consumer.command.pdlforvalter.GetIdentEksistensCommand;
import no.nav.testnav.dollyfasade.consumer.command.pdlforvalter.GetPersonFragmentCommand;
import no.nav.testnav.libs.dto.dollysearchservice.v1.IdentdataDTO;
import no.nav.testnav.libs.dto.pdlforvalter.v1.AvailibilityResponseDTO;
import no.nav.testnav.libs.reactivesecurity.exchange.TokenExchange;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static no.nav.testnav.dollyfasade.utility.JacksonExchangeStrategyUtil.getJacksonStrategy;

@Service
public class PdlForvalterConsumer {

    private final TokenExchange tokenService;
    private final ServerProperties serverProperties;
    private final WebClient webClient;

    public PdlForvalterConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            JsonMapper jsonMapper,
            WebClient webClient) {

        serverProperties = consumers.getPdlForvalter();
        this.tokenService = tokenService;
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .exchangeStrategies(getJacksonStrategy(jsonMapper))
                .build();
    }

    public Flux<AvailibilityResponseDTO> getAvailability(List<String> identer) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetIdentEksistensCommand(webClient, identer, token.getTokenValue())
                        .call());
    }

    public Flux<IdentdataDTO> getPersonFragment(String fragment, Integer sidenummer, Integer sidestorrelse) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetPersonFragmentCommand(webClient, fragment, sidenummer, sidestorrelse, token.getTokenValue())
                        .call())
                .map(ident -> IdentdataDTO.builder()
                        .ident(ident.getIdent())
                        .navn(IdentdataDTO.NavnDTO.builder()
                                .fornavn(ident.getFornavn())
                                .mellomnavn(ident.getMellomnavn())
                                .etternavn(ident.getEtternavn())
                                .build())
                        .build());
    }
}
