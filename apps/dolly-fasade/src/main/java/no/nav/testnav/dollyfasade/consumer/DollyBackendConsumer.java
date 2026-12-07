package no.nav.testnav.dollyfasade.consumer;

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
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostBestillingFraKriterierCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostBestillingFraIdenterCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostGjenopprettBestillingCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PutGjenopprettGruppeCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostGjenopprettPersonCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostImportFraPdlBestillingCommand;
import no.nav.testnav.dollyfasade.consumer.command.dollybackend.PostTestgruppeCommand;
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

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostBestillingFraKriterierCommand(webClient, gruppeId, request, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> opprettFraIdenterBestilling(Long gruppeId, RsDollyBestillingFraIdenterRequest request)
    {
        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostBestillingFraIdenterCommand(webClient, gruppeId, request, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> importFraPdlBestilling(Long gruppeId, RsDollyImportFraPdlRequest request) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostImportFraPdlBestillingCommand(webClient, gruppeId, request, token.getTokenValue())
                        .call());
    }


    public Mono<RsBestillingStatus> getBestillingStatus(Long bestillingId) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new GetBestillingStatusCommand(webClient, bestillingId, token.getTokenValue())
                        .call());
    }

    public Mono<Void> deleteBestilling(Long bestillingId) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new DeleteBestillingCommand(webClient, bestillingId, token.getTokenValue())
                        .call());
    }

    public Mono<RsTestgruppe> opprettTestgruppe(RsOpprettEndreTestgruppe createTestgruppeRequest) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostTestgruppeCommand(webClient, createTestgruppeRequest, token.getTokenValue())
                        .call());
    }

    public Mono<RsTestgruppe> oppdaterTestgruppe(Long gruppeId, RsOpprettEndreTestgruppe testgruppe) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PutTestgruppeCommand(webClient, gruppeId, testgruppe, token.getTokenValue())
                        .call());
    }


    public Mono<Void> deleteTestgruppe(Long gruppeId) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new DeleteTestgruppeCommand(webClient, gruppeId, token.getTokenValue())
                        .call());
    }

    public Mono<RsTestgruppePage> getAllTestgrupper(Integer pageNo, Integer pageSize, String brukerId) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new GetAllTestgrupperCommand(webClient, pageNo, pageSize, brukerId, token.getTokenValue())
                        .call());
    }

    public Mono<RsTestgruppeMedBestillingId> getPaginertTestgruppe(Long gruppeId, Integer pageNo, Integer pageSize, String sortKolonne, String sortRetning) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new GetPaginertTestgruppeCommand(webClient, gruppeId, pageNo, pageSize, sortKolonne, sortRetning, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> gjenopprettGruppe(Long gruppeId, List<String> miljoer) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PutGjenopprettGruppeCommand(webClient, gruppeId, miljoer, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> gjenopprettPerson(String ident, List<String> miljoer) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostGjenopprettPersonCommand(webClient, ident, miljoer, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> gjenopprettBestilling(Long bestillingId, List<String> miljoer) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PostGjenopprettBestillingCommand(webClient, bestillingId, miljoer, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> leggTilPaaGruppe(Long gruppeId, RsDollyBestillingLeggTilPaaGruppe request) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PutLeggTilEndreGruppeCommand(webClient, gruppeId, request, token.getTokenValue())
                        .call());
    }

    public Mono<RsBestillingStatus> leggTilPaaPerson(String ident, RsDollyUpdateRequest request) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new PutLeggTilEndrePersonCommand(webClient, ident, request, token.getTokenValue())
                        .call());
    }

    public Mono<Void> deletePerson(String ident) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new DeletePersonCommand(webClient, ident, token.getTokenValue())
                        .call());
    }

    public Mono<RsBruker> getCurrentBruker() {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new GetCurrentBrukerCommand(webClient, token.getTokenValue())
                        .call());
    }

    public Flux<RsMalBestilling> getMalBestillingerBrukerId(String brukerId) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetMalBestillingerBrukerIdCommand(webClient, brukerId, token.getTokenValue())
                        .call());
    }

    public Mono<RsMalBestillingSimple> getMalBestillingOversikt() {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new GetMalBestillingOversiktCommand(webClient, token.getTokenValue())
                        .call());
    }

    public Mono<RsWhereAmI> navigerTilIdent(String ident, Integer pageSize) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new GetNavigerTilPersonCommand(webClient, ident, pageSize, token.getTokenValue())
                        .call());
    }

    public Flux<GruppeFragment> getGruppeByFragment(String fragment) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetGruppeByFragmentCommand(webClient, fragment, token.getTokenValue())
                        .call());
    }

    public Flux<BestillingFragment> getBestillingByFragment(String fragment) {

        return tokenService.exchange(serverProperties)
                .flatMapMany(token -> new GetBestillingByFragmentCommand(webClient, fragment, token.getTokenValue())
                        .call());
    }

    public Mono<Void> stopBestilling(Long bestillingId) {

        return tokenService.exchange(serverProperties)
                .flatMap(token -> new DeleteStopBestillingCommand(webClient, bestillingId, token.getTokenValue())
                        .call());
    }
}
