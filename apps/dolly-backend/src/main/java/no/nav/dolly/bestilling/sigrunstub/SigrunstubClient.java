package no.nav.dolly.bestilling.sigrunstub;

import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubPensjonsgivendeInntektRequest;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubResponse;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubSummertskattegrunnlagRequest;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubSummertskattegrunnlagRequest.Summertskattegrunnlag;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubVeilledningDTO;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubVeilledningDTO.VeiledningRegel;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsSummertSkattegrunnlag;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static no.nav.dolly.util.TestnorgeIdentUtility.isTestnorgeIdent;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;
import static org.apache.commons.lang3.StringUtils.isNumeric;

@Log4j2
@Service
@RequiredArgsConstructor
public class SigrunstubClient implements ValidationClientRegister {

    private static final String IDENT = "ident";
    private static final String SIGRUNSTUB_SUMMERT = "SIGRUN_SUMMERT:%s";
    private static final String SIGRUNSTUB_PENSJONSGIVENDE = "SIGRUN_PENSJONSGIVENDE:%s";

    private final SigrunstubConsumer sigrunStubConsumer;
    private final ErrorStatusDecoder errorStatusDecoder;
    private final MapperFacade mapperFacade;
    private final TransactionHelperService transactionHelperService;

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        return Flux.merge(
                        doPensjonsgivendeInntekt(bestilling, dollyPerson),
                        doSummertSkattegrunnlag(bestilling, dollyPerson))
                .collect(Collectors.joining(","))
                .flatMap(resultat -> oppdaterStatus(progress, resultat));
    }

    private Flux<String> doSummertSkattegrunnlag(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson) {

        return Flux.merge(Mono.defer(() -> {
                    if (isTestnorgeIdent(dollyPerson.getIdent())) {
                        return sigrunStubConsumer.importCheckSummertSkattegrunnlag(dollyPerson.getIdent())
                                .filter(SigrunstubResponse::isOK)
                                .flatMap(_ ->
                                        sigrunStubConsumer.importSummertSkattegrunnlag(dollyPerson.getIdent())
                                                .map(this::getStatus)
                                                .map(SIGRUNSTUB_SUMMERT::formatted));
                    } else {
                        return Mono.empty();
                    }
                }),

                Mono.just(bestilling)
                        .filter(bestilling1 -> !bestilling1.getSigrunstubSummertSkattegrunnlag().isEmpty())
                        .map(RsDollyUtvidetBestilling::getSigrunstubSummertSkattegrunnlag)
                        .flatMap(summertSkattegrunnlag -> {

                            var context = MappingContextUtils.getMappingContext();
                            context.setProperty(IDENT, dollyPerson.getIdent());

                            var skattegrunnlag = SigrunstubSummertskattegrunnlagRequest.builder()
                                    .summertskattegrunnlag(
                                            mapperFacade.mapAsList(summertSkattegrunnlag, Summertskattegrunnlag.class, context)
                                    ).build();

                            return sigrunStubConsumer.createSigrunstubSummertSkattegrunnlag(skattegrunnlag)
                                    .map(this::getStatus)
                                    .map(SIGRUNSTUB_SUMMERT::formatted);
                        }));
    }

    private Flux<String> doPensjonsgivendeInntekt(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson) {

        return Flux.merge(Mono.defer(() -> {
                    if (isTestnorgeIdent(dollyPerson.getIdent())) {
                        return sigrunStubConsumer.importCheckPensjonsgivendeInntektForFolketrygden(dollyPerson.getIdent())
                                .filter(SigrunstubResponse::isOK)
                                .flatMap(_ -> sigrunStubConsumer.importPensjonsgivendeInntektForFolketrygden(dollyPerson.getIdent()))
                                .map(this::getStatus)
                                .map(SIGRUNSTUB_PENSJONSGIVENDE::formatted);
                    } else {
                        return Mono.empty();
                    }
                }),

                Mono.just(bestilling)
                        .filter(bestilling2 -> !bestilling2.getSigrunstubPensjonsgivende().isEmpty())
                        .map(RsDollyUtvidetBestilling::getSigrunstubPensjonsgivende)
                        .flatMap(pensjonsgivende -> {

                            var context = MappingContextUtils.getMappingContext();
                            context.setProperty(IDENT, dollyPerson.getIdent());

                            var skattegrunnlag =
                                    mapperFacade.mapAsList(pensjonsgivende, SigrunstubPensjonsgivendeInntektRequest.class, context);

                            return sigrunStubConsumer.updatePensjonsgivendeInntekt(skattegrunnlag)
                                    .map(this::getStatus)
                                    .map(SIGRUNSTUB_PENSJONSGIVENDE::formatted);
                        }));
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return transactionHelperService.persister(progress, BestillingProgress::setSigrunstubStatus, status);
    }

    @Override
    public void release(List<String> identer) {

        Flux.merge(sigrunStubConsumer.deletePensjonsgivendeInntekt(identer)
                                .filter(SigrunstubResponse::isOK)
                                .count()
                                .map(antall -> "pensjonsgivende inntekt: " + antall),
                        sigrunStubConsumer.deleteSummertSkattegrunnlag(identer)
                                .filter(SigrunstubResponse::isOK)
                                .count()
                                .map(antall -> "summert skattegrunnlag: " + antall))
                .collect(Collectors.joining(", "))
                .subscribe(response -> log.info("Slettet antall {} fra Sigrunstub", response));
    }

    private String getStatus(SigrunstubResponse response) {

        log.info("Response fra Sigrunstub med data {} ", response);
        return isNull(response.getStatus()) || response.isOK() ?
                getStatus(response.getOpprettelseTilbakemeldingsListe()) :
                ErrorStatusDecoder.encodeStatus(errorStatusDecoder.getErrorText(response.getStatus(), response.getMelding()));
    }

    private static String getStatus(List<SigrunstubResponse.OpprettelseTilbakemelding> tilbakemeldinger) {

        return tilbakemeldinger.stream()
                .allMatch(SigrunstubResponse.OpprettelseTilbakemelding::isOK) ? "OK" :
                ErrorStatusDecoder.encodeStatus("Feil: %s".formatted(
                        tilbakemeldinger.stream()
                                .filter(SigrunstubResponse.OpprettelseTilbakemelding::isError)
                                .map(status -> "Inntektsår: %s, feilmelding: %s".formatted(
                                        status.getInntektsaar(), status.getMessage()))
                                .collect(Collectors.joining(", "))));
    }

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("sigrunstubPensjonsgivende",
                "sigrunstubSummertSkattegrunnlag");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {

        if (!bestilling.getSigrunstubSummertSkattegrunnlag().isEmpty()) {

            return sigrunStubConsumer.getVeiledning()
                    .map(SigrunstubVeilledningDTO::getVeiledningRegel)
                    .flatMapMany(Flux::fromIterable)
                    .collectMap(VeiledningRegel::getTekniskNavn)
                    .map(regler -> bestilling.getSigrunstubSummertSkattegrunnlag().stream()
                            .map(skattegrunnlag -> validateSkattegrunnlag(regler, skattegrunnlag))
                            .collect(Collectors.joining()));
        } else {
            return Mono.empty();
        }
    }

    private String validateSkattegrunnlag(Map<String, VeiledningRegel> regler, RsSummertSkattegrunnlag skattegrunnlag) {

        var inntektsaar = getInntektsaar(skattegrunnlag);
        var builder = new StringBuilder();
        if (isBlank(skattegrunnlag.getInntektsaar())) {
            builder.append("Inntektsår er ikke satt %n");
        } else if (inntektsaar <= 0) {
            builder.append("Inntektsår %s er ikke et gyldig årstall %n".formatted(skattegrunnlag.getInntektsaar()));
        }

        builder.append(validateGrunnlag(regler, inntektsaar, skattegrunnlag.getGrunnlag(), "fastland"));
        builder.append(validateGrunnlag(regler, inntektsaar, skattegrunnlag.getKildeskattPaaLoennGrunnlag(), "kildeskattPaaLoenn"));
        builder.append(validateGrunnlag(regler, inntektsaar, skattegrunnlag.getSvalbardGrunnlag(), "svalbard"));
        return builder.toString();
    }

    private String validateGrunnlag(Map<String, VeiledningRegel> regler, int inntektsaar,
                                    List<RsSummertSkattegrunnlag.Grunnlag> grunnlag, String oppgjoerstype) {

        var builder = new StringBuilder();

        grunnlag.forEach(grunnlag1 -> {
            var regel = regler.get(grunnlag1.getTekniskNavn());
            if (isNull(regel)) {
                builder.append("Fant ingen veiledningsregel for grunnlag %s og oppgjørstype %s %n".formatted(
                        grunnlag1.getTekniskNavn(), oppgjoerstype));
            }
            if (nonNull(regel)) {
                if (inntektsaar > 0 &&
                    (inntektsaar < regel.getFradato().getYear() ||
                     inntektsaar > regel.getTildato().getYear())) {
                    builder.append("Inntektsår %s for grunnlag %s er utenfor gyldig periode for oppgjørstype %s %n".formatted(
                            inntektsaar, grunnlag1.getTekniskNavn(), oppgjoerstype));
                }
                if (!regel.getOppgjoerstype().contains(oppgjoerstype)) {
                    builder.append("Oppgjørstype %s for grunnlag %s er ikke støttet %n".formatted(
                            oppgjoerstype, grunnlag1.getTekniskNavn()));
                }
                grunnlag1.getSpesifisering()
                        .forEach(spesifisering -> {
                            if (!regel.getSpesifikasjonstype().contains(spesifisering.getType())) {
                                builder.append("Spesifikasjonstype %s for grunnlag %s er ikke støttet %n".formatted(
                                        spesifisering.getType(), grunnlag1.getTekniskNavn()));
                            }
                        });
                if (regel.getKategori().equals("-") && isNotBlank(grunnlag1.getKategori()) ||
                    !regel.getKategori().equals("-") && !regel.getKategori().equals(grunnlag1.getKategori())) {

                    builder.append("Kategori %s for grunnlag %s er ikke støttet %n".formatted(
                            grunnlag1.getKategori(), grunnlag1.getTekniskNavn()));
                }

            }
        });

        return builder.toString();
    }

    private int getInntektsaar(RsSummertSkattegrunnlag skattegrunnlag) {

        if (!isNumeric(skattegrunnlag.getInntektsaar())) {
            return 0;
        }

        try {
            return Integer.parseInt(skattegrunnlag.getInntektsaar());
        } catch (NumberFormatException _) {
            return 0;
        }
    }
}