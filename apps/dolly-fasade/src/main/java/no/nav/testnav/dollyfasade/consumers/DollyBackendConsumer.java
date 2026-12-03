package no.nav.testnav.dollyfasade.consumers;

import no.nav.testnav.dollyfasade.config.Consumers;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.DeleteBestillingCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.DeletePersonCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.DeleteTestgruppeCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.GetAllTestgrupperCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.GetBestillingStatusCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.GetPaginertTestgruppeCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PostBestillingFraKriterierCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PostBestillingFraIdenterCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PostGjenopprettBestillingCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PutGjenopprettGruppeCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PostGjenopprettPersonCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PostImportFraPdlBestillingCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PostTestgruppeCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PutLeggTilEndreGruppeCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PutLeggTilEndrePersonCommand;
import no.nav.testnav.dollyfasade.consumers.command.dollybackend.PutTestgruppeCommand;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingLeggTilPaaGruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUpdateRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import no.nav.testnav.libs.reactivesecurity.exchange.TokenExchange;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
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
}
