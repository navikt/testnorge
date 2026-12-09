package no.nav.testnav.dollyfasade.consumer;

import lombok.extern.slf4j.Slf4j;
import lombok.val;
import no.nav.testnav.dollyfasade.config.Consumers;
import no.nav.testnav.dollyfasade.consumer.command.nomproxy.PostNomIdentCommand;
import no.nav.testnav.dollyfasade.dto.GraphQLRequest;
import no.nav.testnav.dollyfasade.dto.NomApiDTO;
import no.nav.testnav.libs.reactivesecurity.exchange.TokenExchange;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Map;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Slf4j
@Service
public class NomApiConsumer {

    private final WebClient webClient;
    private final TokenExchange tokenService;
    private final ServerProperties serverProperties;

    private static final String SINGLE_PERSON_QUERY = "nom/hentNavIdent.graphql";

    private static final String GRAPHQL_REQUEST = getQueryResource();

    public NomApiConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            WebClient webClient) {

        this.tokenService = tokenService;
        serverProperties = consumers.getNomApi();
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .build();
    }

    public Mono<NomApiDTO> getNavIdent(String navident) {

        var graphQLRequest = new GraphQLRequest(GRAPHQL_REQUEST, Map.of("navident", navident));

        return Mono.defer(() -> {
            var started = System.currentTimeMillis();
            log.info("NOM token exchange started");

            return tokenService.exchange(serverProperties)
                    .doOnNext(token -> log.info("NOM token exchange completed"))
                    .doOnError(error -> log.warn(
                            "NOM token exchange failed: exceptionType={}",
                            error.getClass().getSimpleName()))
                    .flatMap(token ->
                            Mono.defer(() -> {
                                        log.info("NOM lookup started");
                                        return new PostNomIdentCommand(
                                                webClient, graphQLRequest, token.getTokenValue()).call();
                                    })
                                    .doOnNext(response -> log.info("NOM lookup response received"))
                                    .doOnError(error -> log.warn(
                                            "NOM lookup failed: exceptionType={}",
                                            error.getClass().getSimpleName())))
                    .doFinally(signal -> log.info(
                            "NOM identity lookup ended: signal={}, elapsedMs={}",
                            signal, System.currentTimeMillis() - started));
        });
    }

    public static String getQueryResource() {

        val resource = new ClassPathResource(SINGLE_PERSON_QUERY);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));

        } catch (IOException e) {
            log.error("Lesing av query ressurs {} feilet", SINGLE_PERSON_QUERY, e);
            throw new ResponseStatusException(
                    INTERNAL_SERVER_ERROR,
                    "Lesing av query ressurs %s feilet".formatted(SINGLE_PERSON_QUERY), e);
        }
    }
}
