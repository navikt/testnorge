package no.nav.testnav.dollyfasade.service;

import lombok.RequiredArgsConstructor;
import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.consumers.TenorSearchConsumer;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.pdldata.PdlPersondata;
import no.nav.testnav.libs.dto.pdlforvalter.v1.AvailibilityResponseDTO;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.TenorRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Objects;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.BooleanUtils.isFalse;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class DollyBestillingService {

    private final DollyBackendConsumer dollyBackendConsumer;
    private final IdentEksistensService identEksistensService;
    private final TenorSearchConsumer tenorSearchConsumer;

    public Mono<RsBestillingStatus> bestillingFraKriterier(Long gruppeId, RsDollyBestillingRequest request) {

        if (isNull(request.getPdldata())) {
            request.setPdldata(new PdlPersondata());
        }
        if (isNull(request.getPdldata().getOpprettNyPerson())) {
            request.getPdldata().setOpprettNyPerson(new PdlPersondata.PdlPerson());
        }
        request.getPdldata().getOpprettNyPerson().setSyntetisk(true);
        request.setNavSyntetiskIdent(true);
        if (isNull(request.getAntall()) || request.getAntall() < 1) {
            request.setAntall(1);
        }
        if (request.getAntall() > 5) {
            request.setAntall(5);
        }

        return dollyBackendConsumer.bestillingFraKriterier(gruppeId, request);
    }

    public Mono<RsBestillingStatus> bestillingFraIdenter(Long gruppeId, RsDollyBestillingFraIdenterRequest request) {

        if (request.getOpprettFraIdenter().isEmpty()) {
            return Mono.error(new ResponseStatusException(BAD_REQUEST, "Ingen identer er angitt for bestilling"));
        }

        return identEksistensService.getAvailSyntetisk(request.getOpprettFraIdenter())
                .filter(AvailibilityResponseDTO::getAvailable)
                .map(AvailibilityResponseDTO::getIdent)
                .take(5)
                .collectList()
                .flatMap(identer -> {
                    if (identer.isEmpty()) {
                        return Mono.error(new ResponseStatusException(BAD_REQUEST, "Ingen av identene er tilgjengelig for oppretting"));
                    }
                    request.setOpprettFraIdenter(identer);
                    return dollyBackendConsumer.opprettFraIdenterBestilling(gruppeId, request);
                });
    }

    public Mono<RsBestillingStatus> importFraPdlBestilling(Long gruppeId, RsDollyImportFraPdlRequest request) {

        if (request.getIdenter().isEmpty()) {
            return Mono.error(new ResponseStatusException(BAD_REQUEST, "Ingen identer er angitt for bestilling"));
        }

        return Flux.fromIterable(request.getIdenter())
                .flatMap(ident -> {
                    var tenorRequest = new TenorRequest();
                    tenorRequest.setIdentifikator(ident);
                    return tenorSearchConsumer.getTestdataOversikt(tenorRequest);
                }, 3)
                .flatMap(response -> {
                    if (response.getStatus().isError()) {
                        return Mono.error(new ResponseStatusException(response.getStatus(), "Kunne ikke hente data fra tenor %s"
                                .formatted(response.getError())));
                    }
                    return Mono.just(response);
                })
                .filter(response -> nonNull(response.getData()) &&
                                    Objects.equals(response.getData().getTreff(), 1) &&
                                    !response.getData().getPersoner().isEmpty() &&
                                    isFalse(response.getData().getPersoner().getFirst().getIBruk()))
                .mapNotNull(response -> response.getData().getPersoner().getFirst().getId())
                .take(5)
                .collectList()
                .flatMap(identer -> {
                    if (identer.isEmpty()) {
                        return Mono.error(new ResponseStatusException(BAD_REQUEST, "Ingen av identene er tilgjengelig for oppretting"));
                    }
                    request.setIdenter(identer);
                    return dollyBackendConsumer.importFraPdlBestilling(gruppeId, request);
                });
    }
}
