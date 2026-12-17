package no.nav.dolly.bestilling.sigrunstub;

import ma.glasnost.orika.MapperFacade;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubPensjonsgivendeInntektRequest;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubResponse;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubVeilledningDTO;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubVeilledningDTO.VeiledningRegel;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsPensjonsgivendeForFolketrygden;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsSummertSkattegrunnlag;
import no.nav.dolly.service.TransactionHelperService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.List;

import static java.util.Collections.singletonList;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SigrunstubClientTest {

    private static final String IDENT = "11111111";

    @Mock
    private SigrunstubConsumer sigrunStubConsumer;

    @Mock
    private MapperFacade mapperFacade;

    @Mock
    private TransactionHelperService transactionHelperService;

    @Captor
    ArgumentCaptor<String> statusCaptor;

    @InjectMocks
    private SigrunstubClient sigrunStubClient;

    @Test
    void gjenopprett_ingendata() {

        when(transactionHelperService.persister(any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(sigrunStubClient.gjenopprett(new RsDollyBestillingRequest(), DollyPerson.builder().ident(IDENT).build(),
                new BestillingProgress()))
                .expectNextCount(0)
                .verifyComplete();
    }

    @Test
    void gjenopprett_sigrunstubPensjonsgivendeInntekt_feiler() {

        var progress = new BestillingProgress();
        when(sigrunStubConsumer.updatePensjonsgivendeInntekt(anyList()))
                .thenReturn(Mono.just(SigrunstubResponse.builder()
                        .opprettelseTilbakemeldingsListe(List.of(SigrunstubResponse.OpprettelseTilbakemelding.builder()
                                .inntektsaar("1978")
                                .message("En feil har oppstått")
                                .status(400)
                                .build()))
                        .build()));

        when(mapperFacade.mapAsList(anyList(), eq(SigrunstubPensjonsgivendeInntektRequest.class), any(MappingContext.class)))
                .thenReturn(List.of(new SigrunstubPensjonsgivendeInntektRequest()));
        when(transactionHelperService.persister(any(), any(), any())).thenReturn(Mono.just(progress));

        var request = new RsDollyBestillingRequest();
        request.setSigrunstubPensjonsgivende(List.of(new RsPensjonsgivendeForFolketrygden()));

        StepVerifier.create(sigrunStubClient.gjenopprett(request,
                                DollyPerson.builder().ident(IDENT).build(), progress))
                .assertNext(_ -> {
                    verify(transactionHelperService, times(1))
                            .persister(any(BestillingProgress.class), any(), statusCaptor.capture());
                    assertThat(statusCaptor.getValue(), Matchers.is(equalTo("SIGRUN_PENSJONSGIVENDE:Feil= " +
                            "Inntektsår= 1978; feilmelding= En feil har oppstått")));
                })
                .verifyComplete();
    }

    @Test
    void gjenopprett_sigrunstubPensjonsgivendeInntekt_ok() {

        var request = new RsDollyBestillingRequest();
        var progress = new BestillingProgress();
        request.setSigrunstubPensjonsgivende(singletonList(new RsPensjonsgivendeForFolketrygden()));

        when(mapperFacade.mapAsList(anyList(), eq(SigrunstubPensjonsgivendeInntektRequest.class), any(MappingContext.class)))
                .thenReturn(List.of(new SigrunstubPensjonsgivendeInntektRequest()));

        when(sigrunStubConsumer.updatePensjonsgivendeInntekt(anyList())).thenReturn(Mono.just(SigrunstubResponse.builder()
                .opprettelseTilbakemeldingsListe(List.of(SigrunstubResponse.OpprettelseTilbakemelding.builder()
                        .status(200)
                        .build()))
                .build()));
        when(transactionHelperService.persister(any(), any(), any())).thenReturn(Mono.just(progress));

        StepVerifier.create(sigrunStubClient.gjenopprett(request, DollyPerson.builder().ident(IDENT).isOpprett(true).build(),
                                new BestillingProgress()))
                .assertNext(_ -> {
                    verify(transactionHelperService, times(1))
                            .persister(any(BestillingProgress.class), any(), statusCaptor.capture());
                    assertThat(statusCaptor.getValue(), Matchers.is(equalTo("SIGRUN_PENSJONSGIVENDE:OK")));
                })
                .verifyComplete();

        verify(sigrunStubConsumer).updatePensjonsgivendeInntekt(anyList());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "abc", "2024x", "2147483648", "0", "-2024"})
    void shouldReportInvalidIncomeYearOnceWithoutRangeErrors(String inntektsaar) {

        var request = validationRequest(inntektsaar);

        StepVerifier.create(sigrunStubClient.validate(request))
                .assertNext(message -> {
                    assertThat(message).containsOnlyOnce("Inntektsår")
                            .doesNotContain("utenfor gyldig periode");
                    assertThat(message).contains(isBlank(inntektsaar)
                            ? "er ikke satt" : "er ikke et gyldig årstall");
                })
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(strings = {"2020", "2024", "2025"})
    void shouldAcceptIncomeYearsWithinInclusiveRuleBounds(String inntektsaar) {

        StepVerifier.create(sigrunStubClient.validate(validationRequest(inntektsaar)))
                .expectNext("")
                .verifyComplete();
    }

    @ParameterizedTest
    @ValueSource(strings = {"2019", "2026"})
    void shouldValidateIncomeYearRangeForAllGroundLists(String inntektsaar) {

        StepVerifier.create(sigrunStubClient.validate(validationRequest(inntektsaar)))
                .assertNext(message -> assertThat(message)
                        .contains("Inntektsår " + inntektsaar, "utenfor gyldig periode",
                                "oppgjørstype fastland", "oppgjørstype kildeskattPaaLoenn", "oppgjørstype svalbard")
                        .doesNotContain("er ikke satt", "er ikke et gyldig årstall"))
                .verifyComplete();
    }

    private RsDollyBestillingRequest validationRequest(String inntektsaar) {

        var regel = VeiledningRegel.builder()
                .tekniskNavn("samletLoennsinntekt")
                .kategori("-")
                .oppgjoerstype(List.of("fastland", "kildeskattPaaLoenn", "svalbard"))
                .spesifikasjonstype(List.of())
                .fradato(LocalDate.of(2020, 1, 1))
                .tildato(LocalDate.of(2025, 12, 31))
                .build();
        when(sigrunStubConsumer.getVeiledning()).thenReturn(Mono.just(SigrunstubVeilledningDTO.builder()
                .veiledningRegel(List.of(regel))
                .build()));

        var grunnlag = List.of(RsSummertSkattegrunnlag.Grunnlag.builder()
                .tekniskNavn(regel.getTekniskNavn())
                .build());
        var request = new RsDollyBestillingRequest();
        request.setSigrunstubSummertSkattegrunnlag(List.of(RsSummertSkattegrunnlag.builder()
                .inntektsaar(inntektsaar)
                .grunnlag(grunnlag)
                .kildeskattPaaLoennGrunnlag(grunnlag)
                .svalbardGrunnlag(grunnlag)
                .build()));
        return request;
    }
}