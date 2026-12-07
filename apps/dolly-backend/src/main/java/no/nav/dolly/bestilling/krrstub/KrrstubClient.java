package no.nav.dolly.bestilling.krrstub;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.ClientRegister;
import no.nav.dolly.bestilling.krrstub.dto.DigitalKontaktdataResponse;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.domain.resultset.krrstub.DigitalKontaktdata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.krrstub.RsDigitalKontaktdata;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.service.TransactionHelperService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

import static java.util.Objects.nonNull;

@Slf4j
@Service
@RequiredArgsConstructor
public class KrrstubClient implements ClientRegister {

    private final KrrstubConsumer krrstubConsumer;
    private final MapperFacade mapperFacade;
    private final ErrorStatusDecoder errorStatusDecoder;
    private final TransactionHelperService transactionHelperService;

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        if (nonNull(bestilling.getKrrstub())) {

            var context = new MappingContext.Factory().getContext();
            context.setProperty("ident", dollyPerson.getIdent());
            context.setProperty("bestilling", bestilling);

            var digitalKontaktdataRequest = mapperFacade.map(
                    nonNull(bestilling.getKrrstub()) ? bestilling.getKrrstub() : new RsDigitalKontaktdata(),
                    DigitalKontaktdata.class, context);

            return deleteKontaktdataPerson(dollyPerson.getIdent(), dollyPerson.isOpprettEndre())
                    .flatMap(_ -> krrstubConsumer.createDigitalKontaktdata(digitalKontaktdataRequest))
                    .map(this::getStatus)
                    .flatMap(status -> oppdaterStatus(progress, status));
        }

        return Mono.empty();
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress, BestillingProgress::setKrrstubStatus, status);
    }

    @Override
    public void release(List<String> identer) {

        krrstubConsumer.deleteKontaktdata(identer)
                .collectList()
                .subscribe(resp -> log.info("Slettet antall {} identer fra Krrstub", resp.size()));
    }

    private Mono<DigitalKontaktdataResponse> deleteKontaktdataPerson(String ident, boolean opprettEndre) {

        return !opprettEndre ? krrstubConsumer.deleteKontaktdataPerson(ident)
                .map(status -> {
                    log.info("Kontaktdata slettet ident {} status {} ", ident, status.getStatus());
                    return status;
                }) :
                Mono.just(new DigitalKontaktdataResponse());
    }

    private String getStatus(DigitalKontaktdataResponse response) {

        return response.getStatus().is2xxSuccessful() ? "OK" :
                errorStatusDecoder.getErrorText(response.getStatus(), response.getMelding());
    }
}
