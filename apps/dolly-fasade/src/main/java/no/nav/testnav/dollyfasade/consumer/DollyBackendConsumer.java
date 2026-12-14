package no.nav.testnav.dollyfasade.consumer;

import no.nav.dolly.libs.security.config.ReactiveRequestContext;
import no.nav.testnav.dollyfasade.config.Consumers;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.DeleteBestillingCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.DeletePersonCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.DeleteStopBestillingCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.DeleteTestgruppeCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetAllTestgrupperCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetBestillingByFragmentCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetBestillingStatusCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetCurrentBrukerCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetGruppeByFragmentCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetMalBestillingOversiktCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetMalBestillingerBrukerIdCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetNavigerTilPersonCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.GetPaginertTestgruppeCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostBestillingFraIdenterCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostBestillingFraKriterierCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostGjenopprettBestillingCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostGjenopprettPersonCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostImportFraPdlBestillingCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostTestgruppeCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PutGjenopprettGruppeCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PutLeggTilEndreGruppeCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PutLeggTilEndrePersonCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PutTestgruppeCommand;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingLeggTilPaaGruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUpdateRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.BestillingFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsMalBestillingSimple;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.RsBruker;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.GruppeFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import no.nav.testnav.libs.dto.dollybackend.v1.navigering.RsWhereAmI;
import no.nav.testnav.libs.reactivesecurity.exchange.TokenExchange;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.function.BiFunction;

import static no.nav.testnav.libs.reactivecore.web.WebClientHeader.USER_ID;

@Service
public class DollyBackendConsumer {

    private final WebClient webClient;
    private final TokenExchange tokenService;
    private final ServerProperties serverProperties;

    public DollyBackendConsumer(
            TokenExchange tokenService,
            Consumers consumers,
            WebClient webClient) {

        this.tokenService = tokenService;
        serverProperties = consumers.getDollyBackend();
        this.webClient = webClient
                .mutate()
                .baseUrl(serverProperties.getUrl())
                .build();
    }

    public Mono<RsBestillingStatus> bestillingFraKriterier(Long gruppeId, RsDollyBestillingRequest request) {

        return executeWithUser((userId, token) ->
                new PostBestillingFraKriterierCommand(webClient, gruppeId, request, userId, token).call());
    }

    public Mono<RsBestillingStatus> opprettFraIdenterBestilling(Long gruppeId, RsDollyBestillingFraIdenterRequest request) {

        return executeWithUser((userId, token) -> new PostBestillingFraIdenterCommand(webClient, gruppeId, request, userId, token)
                .call());
    }

    public Mono<RsBestillingStatus> importFraPdlBestilling(Long gruppeId, RsDollyImportFraPdlRequest request) {

        return executeWithUser((userId, token) ->  new PostImportFraPdlBestillingCommand(webClient, gruppeId, request, userId, token)
                        .call());
    }

    public Mono<RsBestillingStatus> getBestillingStatus(Long bestillingId) {

        return executeWithUser((userId, token) -> new GetBestillingStatusCommand(webClient, bestillingId, userId, token)
                        .call());
    }

    public Mono<Void> deleteBestilling(Long bestillingId) {

        return executeWithUser((userId, token) ->  new DeleteBestillingCommand(webClient, bestillingId, userId, token)
                        .call());
    }

    public Mono<RsTestgruppe> opprettTestgruppe(RsOpprettEndreTestgruppe createTestgruppeRequest) {

        return executeWithUser((userId, token) ->  new PostTestgruppeCommand(webClient, createTestgruppeRequest, userId, token)
                        .call());
    }

    public Mono<RsTestgruppe> oppdaterTestgruppe(Long gruppeId, RsOpprettEndreTestgruppe testgruppe) {

            return executeWithUser((userId, token) -> new PutTestgruppeCommand(webClient, gruppeId, testgruppe, userId, token)
                        .call());
    }


    public Mono<Void> deleteTestgruppe(Long gruppeId) {

        return executeWithUser((userId, token) -> new DeleteTestgruppeCommand(webClient, gruppeId, userId, token)
                        .call());
    }

    public Mono<RsTestgruppePage> getAllTestgrupper(Integer pageNo, Integer pageSize, String brukerId) {

        return executeWithUser((userId, token) -> new GetAllTestgrupperCommand(webClient, pageNo, pageSize, brukerId, userId, token)
                        .call());
    }

    public Mono<RsTestgruppeMedBestillingId> getPaginertTestgruppe(Long gruppeId, Integer pageNo, Integer pageSize, String sortKolonne, String sortRetning) {

        return executeWithUser((userId, token) -> new GetPaginertTestgruppeCommand(webClient, gruppeId, pageNo, pageSize, sortKolonne, sortRetning, userId, token)
                        .call());
    }

    public Mono<RsBestillingStatus> gjenopprettGruppe(Long gruppeId, List<String> miljoer) {

        return executeWithUser((userId, token) -> new PutGjenopprettGruppeCommand(webClient, gruppeId, miljoer, userId, token)
                        .call());
    }

    public Mono<RsBestillingStatus> gjenopprettPerson(String ident, List<String> miljoer) {

        return executeWithUser((userId, token) -> new PostGjenopprettPersonCommand(webClient, ident, miljoer, userId, token)
                        .call());
    }

    public Mono<RsBestillingStatus> gjenopprettBestilling(Long bestillingId, List<String> miljoer) {

        return executeWithUser((userId, token) -> new PostGjenopprettBestillingCommand(webClient, bestillingId, miljoer, userId, token)
                        .call());
    }

    public Mono<RsBestillingStatus> leggTilPaaGruppe(Long gruppeId, RsDollyBestillingLeggTilPaaGruppe request) {

        return executeWithUser((userId, token) -> new PutLeggTilEndreGruppeCommand(webClient, gruppeId, request, userId, token)
                        .call());
    }

    public Mono<RsBestillingStatus> leggTilPaaPerson(String ident, RsDollyUpdateRequest request) {

        return executeWithUser((userId, token) -> new PutLeggTilEndrePersonCommand(webClient, ident, request, userId, token)
                        .call());
    }

    public Mono<Void> deletePerson(String ident) {

        return executeWithUser((userId, token) -> new DeletePersonCommand(webClient, ident, userId, token)
                        .call());
    }

    public Mono<RsBruker> getCurrentBruker() {

        return executeWithUser((userId, token) -> new GetCurrentBrukerCommand(webClient, userId, token)
                        .call());
    }

    public Flux<RsMalBestilling> getMalBestillingerBrukerId(String brukerId) {

        return executeManyWithUser((userId, token) -> new GetMalBestillingerBrukerIdCommand(webClient, brukerId, userId, token)
                        .call());
    }

    public Mono<RsMalBestillingSimple> getMalBestillingOversikt() {

        return executeWithUser((userId, token) -> new GetMalBestillingOversiktCommand(webClient, userId, token)
                        .call());
    }

    public Mono<RsWhereAmI> navigerTilIdent(String ident, Integer pageSize) {

        return executeWithUser((userId, token) -> new GetNavigerTilPersonCommand(webClient, ident, pageSize, userId, token)
                        .call());
    }

    public Flux<GruppeFragment> getGruppeByFragment(String fragment) {

        return executeManyWithUser((userId, token) -> new GetGruppeByFragmentCommand(webClient, fragment, userId, token)
                        .call());
    }

    public Flux<BestillingFragment> getBestillingByFragment(String fragment) {

        return executeManyWithUser((userId, token) -> new GetBestillingByFragmentCommand(webClient, fragment, userId, token)
                        .call());
    }

    public Mono<Void> stopBestilling(Long bestillingId) {

        return executeWithUser((userId, token) -> new DeleteStopBestillingCommand(webClient, bestillingId, userId, token)
                        .call());
    }

    private <T> Mono<T> executeWithUser(BiFunction<String, String, Mono<T>> operation) {

        return ReactiveRequestContext.getContext()
                .flatMap(context -> tokenService.exchange(serverProperties)
                        .flatMap(token -> operation.apply(
                                context.getHeaders().getFirst(USER_ID),
                                token.getTokenValue())));
    }

    private <T> Flux<T> executeManyWithUser(BiFunction<String, String, Flux<T>> operation) {

        return ReactiveRequestContext.getContext()
                .flatMapMany(context -> tokenService.exchange(serverProperties)
                        .flatMapMany(token -> operation.apply(
                                context.getHeaders().getFirst(USER_ID),
                                token.getTokenValue())));
    }
}