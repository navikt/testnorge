package no.nav.dolly.bestilling.inntektstub;

import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.ConsumerStatus;
import no.nav.dolly.bestilling.inntektstub.command.InntektstubCheckImportCommand;
import no.nav.dolly.bestilling.inntektstub.command.InntektstubDeleteCommand;
import no.nav.dolly.bestilling.inntektstub.command.InntektstubDeleteMonthCommand;
import no.nav.dolly.bestilling.inntektstub.command.InntektstubGetCommand;
import no.nav.dolly.bestilling.inntektstub.command.InntektstubPostCommand;
import no.nav.dolly.bestilling.inntektstub.command.InntektstubValideringCommand;
import no.nav.dolly.bestilling.inntektstub.domain.DeleteMonthDTO;
import no.nav.dolly.bestilling.inntektstub.domain.ResponseDTO;
import no.nav.dolly.bestilling.inntektstub.domain.Inntektsinformasjon;
import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.dolly.config.Consumers;
import no.nav.dolly.metrics.Timed;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import no.nav.testnav.libs.standalone.reactivesecurity.exchange.TokenExchange;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static no.nav.dolly.util.JacksonExchangeStrategyUtil.getJacksonStrategy;

@Service
@Slf4j
public class InntektstubConsumer extends ConsumerStatus {

    private static final int BLOCK_SIZE = 10;

    private final WebClient webClient;
    private final TokenExchange tokenService;
    private final ServerProperties serverProperties;

    public InntektstubConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            JsonMapper jsonMapper,
            WebClient webClient) {

        this.tokenService = tokenService;
        serverProperties = consumers.getTestnavDollyProxy();
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .exchangeStrategies(getJacksonStrategy(jsonMapper))
                .build();
    }

    @Timed(name = "providers", tags = {"operation", "inntk_getInntekter"})
    public Flux<Inntektsinformasjon> getInntekter(String ident) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new InntektstubGetCommand(webClient, ident, token.getTokenValue()).call());
    }

    @Timed(name = "providers", tags = {"operation", "inntk_deleteInntekter"})
    public Mono<List<String>> deleteInntekter(List<String> identer) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> Flux.range(0, (identer.size() / BLOCK_SIZE) + 1)
                        .delayElements(Duration.ofMillis(100))
                        .map(index -> new InntektstubDeleteCommand(webClient,
                                identer.subList(index * BLOCK_SIZE, Math.min((index + 1) * BLOCK_SIZE, identer.size())),
                                token.getTokenValue()).call())
                        .flatMap(Flux::from))
                .collectList();
    }

    @Timed(name = "providers", tags = {"operation", "inntk_postInntekter"})
    public Flux<Inntektsinformasjon> postInntekter(List<Inntektsinformasjon> inntektsinformasjon) {

        if (inntektsinformasjon.isEmpty()) {
            return Flux.empty();
        }

        log.info("Sender inntektstub: {}", inntektsinformasjon);

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new InntektstubPostCommand(webClient, inntektsinformasjon, token.getTokenValue()).call());
    }

    @Timed(name = "providers", tags = {"operation", "inntk_import"})
    public Mono<ResponseDTO> sjekkImporterInntekt(String ident, Boolean isCheck) {

        log.info("Import av inntekt for {}", ident);

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InntektstubCheckImportCommand(webClient, isCheck, ident, token.getTokenValue()).call());
    }

    @Timed(name = "providers", tags = {"operation", "inntk_deleteMaanedInntekt"})
    public Mono<ResponseDTO> slettSpesifikkMaaned(DeleteMonthDTO slettMaaned) {

        log.info("Delete av inntektsmåned for {} {}", slettMaaned.getNorskIdent(), slettMaaned.getAarMaaned());

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InntektstubDeleteMonthCommand(webClient,
                        slettMaaned, token.getTokenValue()).call());
    }

    public Mono<Map<String, List<String>>> validerInntekter(ValideringRequest request) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new InntektstubValideringCommand(webClient, request, token.getTokenValue()).call());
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
