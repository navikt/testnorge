package no.nav.dolly.bestilling.instdata;

import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.ConsumerStatus;
import no.nav.dolly.bestilling.instdata.command.InstdataDeleteCommand;
import no.nav.dolly.bestilling.instdata.command.InstdataGetCommand;
import no.nav.dolly.bestilling.instdata.command.InstdataGetMiljoerCommand;
import no.nav.dolly.bestilling.instdata.command.InstdataKdiDeleteCommand;
import no.nav.dolly.bestilling.instdata.command.InstdataKdiPostCommand;
import no.nav.dolly.bestilling.instdata.command.InstdataPostCommand;
import no.nav.dolly.bestilling.instdata.command.InstdataPutCommand;
import no.nav.dolly.bestilling.instdata.domain.InstdataDTO;
import no.nav.dolly.bestilling.instdata.domain.InstdataKdiDTO;
import no.nav.dolly.bestilling.instdata.domain.InstdataKdiResponse;
import no.nav.dolly.bestilling.instdata.domain.InstdataResponse;
import no.nav.dolly.bestilling.instdata.domain.MiljoerResponse;
import no.nav.dolly.config.Consumers;
import no.nav.dolly.metrics.Timed;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import no.nav.testnav.libs.standalone.reactivesecurity.exchange.TokenExchange;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

import static org.apache.commons.lang3.StringUtils.isBlank;

@Slf4j
@Service
public class InstdataConsumer extends ConsumerStatus {

    private final WebClient webClient;
    private final TokenExchange tokenService;
    private final ServerProperties serverProperties;

    private static final MiljoerResponse miljoerResponseCache = new MiljoerResponse();

    public InstdataConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            WebClient webClient) {

        this.tokenService = tokenService;
        serverProperties = consumers.getTestnavDollyProxy();
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .build();
    }

    @Timed(name = "providers", tags = {"operation", "inst_getMiljoer"})
    public Mono<MiljoerResponse> getMiljoer() {

        if (!miljoerResponseCache.getInstitusjonsoppholdEnvironments().isEmpty() && !miljoerResponseCache.getKdiEnvironments().isEmpty()) {
            return Mono.just(miljoerResponseCache);
        }
        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InstdataGetMiljoerCommand(webClient, token.getTokenValue()).call())
                .doOnNext(miljoerResponse -> {
                        miljoerResponseCache.setInstitusjonsoppholdEnvironments(miljoerResponse.getInstitusjonsoppholdEnvironments());
                        miljoerResponseCache.setKdiEnvironments(miljoerResponse.getKdiEnvironments());
                });
    }

    @Timed(name = "providers", tags = {"operation", "inst_getInstdata"})
    public Mono<InstdataResponse> getInstdata(String ident, String environment) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InstdataGetCommand(webClient, ident, environment, token.getTokenValue()).call());
    }

    @Timed(name = "providers", tags = {"operation", "inst_deleteInstdata"})
    public Mono<List<InstdataResponse>> deleteInstdata(List<String> identer) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InstdataGetMiljoerCommand(webClient, token.getTokenValue()).call()
                        .flatMap(miljoer -> Flux.fromIterable(identer)
                                .flatMap(ident -> new InstdataDeleteCommand(webClient,
                                        ident, miljoer.getInstitusjonsoppholdEnvironments(), token.getTokenValue()).call())
                                .collectList()));
    }

    @Timed(name = "providers", tags = {"operation", "inst_deleteInstdataKdi"})
    public Mono<List<InstdataKdiResponse>> deleteInstKdiData(List<String> identer) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InstdataGetMiljoerCommand(webClient, token.getTokenValue()).call()
                        .flatMapMany(miljoer -> Flux.fromIterable(identer)
                                .flatMap(ident -> Flux.fromIterable(miljoer.getKdiEnvironments())
                                        .flatMap(miljoe -> new InstdataKdiDeleteCommand(webClient,
                                                ident, miljoe, token.getTokenValue()).call())))
                        .collectList());
    }

    @Timed(name = "providers", tags = {"operation", "inst_postInstdata"})
    public Flux<InstdataResponse> postInstdata(List<InstdataDTO> instdata, String environment) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> Flux.fromIterable(instdata)
                        .flatMap(opphold -> isBlank(opphold.getOppholdId()) ?
                                new InstdataPostCommand(webClient, opphold, environment,
                                        token.getTokenValue()).call() :
                                new InstdataPutCommand(webClient, opphold, environment,
                                        token.getTokenValue()).call()));
    }

    @Timed(name = "providers", tags = {"operation", "inst_postInstdataKdi"})
    public Mono<InstdataKdiResponse> postInstdataKdi(InstdataKdiDTO instdata, String ident) {

        log.info("Instdata KDI oppretting {}", instdata);
        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InstdataKdiPostCommand(webClient, ident, instdata,
                        token.getTokenValue()).call());
    }

    @Override
    public String serviceUrl() {
        return serverProperties.getUrl();
    }

    @Override
    public String consumerName() {
        return "testnav-dolly-proxy";
    }

}
