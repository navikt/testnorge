package no.nav.dolly.bestilling.organisasjonforvalter;

import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.organisasjonforvalter.command.GetOrganisasjonCommand;
import no.nav.dolly.bestilling.organisasjonforvalter.command.GetOrganisasjonFraMiljoeCommand;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.BestillingRequest;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.BestillingResponse;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.DeployRequest;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.DeployResponse;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.OrganisasjonDeployStatus;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.OrganisasjonDetaljer;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.OrganisasjonFraMiljoeDTO;
import no.nav.dolly.config.Consumers;
import no.nav.dolly.metrics.Timed;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import no.nav.testnav.libs.reactivecore.web.WebClientHeader;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import no.nav.testnav.libs.standalone.reactivesecurity.exchange.TokenExchange;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static java.lang.String.format;
import static no.nav.dolly.domain.CommonKeysAndUtils.CONSUMER;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CALL_ID;
import static no.nav.dolly.domain.CommonKeysAndUtils.HEADER_NAV_CONSUMER_ID;
import static no.nav.dolly.util.JacksonExchangeStrategyUtil.getJacksonStrategy;

@Slf4j
@Service
public class OrganisasjonConsumer {

    private static final String ORGANISASJON_FORVALTER_URL = "/api/v2/organisasjoner";
    private static final String ORGANISASJON_DEPLOYMENT_URL = ORGANISASJON_FORVALTER_URL + "/ordre";
    private static final String ORGANISASJON_STATUS_URL = ORGANISASJON_FORVALTER_URL + "/ordrestatus";

    private final TokenExchange tokenService;
    private final WebClient webClient;
    private final ServerProperties serverProperties;

    private static final Map<String, Map<String, OrganisasjonFraMiljoeDTO>> orgCache = new HashMap<>();

    public OrganisasjonConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            JsonMapper jsonMapper,
            WebClient webClient) {

        this.tokenService = tokenService;
        serverProperties = consumers.getTestnavOrganisasjonForvalter();
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .exchangeStrategies(getJacksonStrategy(jsonMapper))
                .build();
    }

    @Timed(name = "providers", tags = {"operation", "organisasjon-hent"})
    public Flux<OrganisasjonDetaljer> hentOrganisasjon(List<String> orgnumre) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetOrganisasjonCommand(webClient, orgnumre, token.getTokenValue()).call());
    }

    @Timed(name = "providers", tags = {"operation", "organisasjon-status-hent"})
    public Mono<OrganisasjonDeployStatus> hentOrganisasjonStatus(List<String> orgnumre) {
        var navCallId = getNavCallId();
        log.info("Organisasjon hent request sendt, callId: {}, consumerId: {}", navCallId, CONSUMER);

        return tokenService.exchange(serverProperties)
                .flatMap(token -> webClient
                        .get()
                        .uri(uriBuilder ->
                                uriBuilder.path(ORGANISASJON_STATUS_URL)
                                        .queryParam("orgnumre", orgnumre)
                                        .build())
                        .headers(WebClientHeader.bearer(token.getTokenValue()))
                        .header(HEADER_NAV_CALL_ID, navCallId)
                        .header(HEADER_NAV_CONSUMER_ID, CONSUMER)
                        .retrieve()
                        .bodyToMono(OrganisasjonDeployStatus.class)
                        .doOnError(WebClientError.logTo(log))
                        .retryWhen(WebClientError.is5xxException())
                        .onErrorResume(WebClientResponseException.NotFound.class, _ -> Mono.empty())
                );
    }

    @Timed(name = "providers", tags = {"operation", "organisasjon-opprett"})
    public Mono<BestillingResponse> postOrganisasjon(BestillingRequest bestillingRequest) {
        var navCallId = getNavCallId();
        log.info("Organisasjon oppretting sendt, callId: {}, consumerId: {}", navCallId, CONSUMER);
        return tokenService
                .exchange(serverProperties)
                .flatMap(token -> webClient
                        .post()
                        .uri(uriBuilder -> uriBuilder.path(ORGANISASJON_FORVALTER_URL).build())
                        .headers(WebClientHeader.bearer(token.getTokenValue()))
                        .header(HEADER_NAV_CALL_ID, navCallId)
                        .header(HEADER_NAV_CONSUMER_ID, CONSUMER)
                        .bodyValue(bestillingRequest)
                        .retrieve()
                        .bodyToMono(BestillingResponse.class)
                );
    }

    @Timed(name = "providers", tags = {"operation", "organisasjon-deploy"})
    public Mono<DeployResponse> deployOrganisasjon(DeployRequest request) {

        var navCallId = getNavCallId();
        log.info("Organisasjon deploy sendt, callId: {}, consumerId: {}", navCallId, CONSUMER);

        return sendDeployOrganisasjonRequest(request, navCallId);
    }

    public Mono<Map<String, OrganisasjonFraMiljoeDTO>> hentOrganisasjonFraMiljoe(String orgnummer) {

        if (orgCache.containsKey(orgnummer)) {
            return Mono.just(orgCache.get(orgnummer));
        } else {
            return tokenService.exchange(serverProperties)
                    .flatMapMany(token -> new GetOrganisasjonFraMiljoeCommand(webClient, orgnummer, token.getTokenValue()).call())
                    .next()
                    .doOnNext(result -> orgCache.put(orgnummer, result));
        }
    }

    private Mono<DeployResponse> sendDeployOrganisasjonRequest(DeployRequest deployRequest, String callId) {

        return tokenService
                .exchange(serverProperties)
                .flatMap(token -> webClient
                        .post()
                        .uri(uriBuilder -> uriBuilder.path(ORGANISASJON_DEPLOYMENT_URL).build())
                        .headers(WebClientHeader.bearer(token.getTokenValue()))
                        .header(HEADER_NAV_CALL_ID, callId)
                        .header(HEADER_NAV_CONSUMER_ID, CONSUMER)
                        .bodyValue(deployRequest)
                        .retrieve()
                        .bodyToMono(DeployResponse.class)
                );
    }

    private static String getNavCallId() {
        return format("%s %s", CONSUMER, UUID.randomUUID());
    }
}
