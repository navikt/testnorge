package no.nav.dolly.bestilling.aareg;

import lombok.val;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.aareg.domain.ArbeidsforholdRespons;
import no.nav.dolly.bestilling.organisasjonforvalter.OrganisasjonConsumer;
import no.nav.dolly.bestilling.organisasjonforvalter.domain.OrganisasjonFraMiljoeDTO;
import no.nav.dolly.config.ApplicationConfig;
import no.nav.dolly.consumer.kodeverk.KodeverkConsumer;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAareg;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAktoerPerson;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAnsettelsesPeriode;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsArbeidsavtale;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsFartoy;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsOrganisasjon;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.testnav.libs.dto.aareg.v1.Arbeidsforhold;
import no.nav.testnav.libs.dto.aareg.v1.OrdinaerArbeidsavtale;
import no.nav.testnav.libs.dto.aareg.v1.Organisasjon;
import no.nav.testnav.libs.dto.aareg.v1.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.Collections.singleton;
import static java.util.Collections.singletonList;
import static org.assertj.core.api.Assertions.assertThatList;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AaregClientTest {

    private static final String IDENT = "111111111111";
    private static final String ENV = "q2";
    private static final String ORGNUMMER = "222222222";
    private static final String ORDINAERT = "ordinaertArbeidsforhold";
    private static final String MARITIMT = "maritimtArbeidsforhold";
    private static final String YRKE = "121232";

    @Mock
    private ApplicationConfig applicationConfig;

    @Mock
    private AaregConsumer aaregConsumer;

    @Mock
    private MapperFacade mapperFacade;

    @Mock
    private KodeverkConsumer kodeverkConsumer;

    @Mock
    private OrganisasjonConsumer organisasjonConsumer;

    @Mock
    private TransactionHelperService transactionHelperService;

    @Mock
    private BestillingProgress bestillingProgress;

    @Captor
    ArgumentCaptor<String> statusCaptor;

    @InjectMocks
    private AaregClient aaregClient;

    @BeforeEach
    void setup() {
        statusCaptor = ArgumentCaptor.forClass(String.class);
    }

    @Test
    void shouldSkipValidationWhenNoEmploymentIsRequested() {
        StepVerifier.create(aaregClient.valider(new RsDollyUtvidetBestilling())).verifyComplete();

        verifyNoInteractions(organisasjonConsumer, kodeverkConsumer);
    }

    @Test
    void shouldRejectMissingOrUnsupportedEnvironmentBeforeLookups() {
        var arbeidsforhold = arbeidsforholdMedOrganisasjon(ORGNUMMER);

        StepVerifier.create(aaregClient.valider(bestilling(Set.of(), arbeidsforhold)))
                .expectNextMatches(status -> status.contains("Du må velge minst ett") && status.contains("environments"))
                .verifyComplete();
        StepVerifier.create(aaregClient.valider(bestilling(Set.of(ENV, "q3"), arbeidsforhold)))
                .expectNextMatches(status -> status.contains("[q3]") && status.contains("ikke støttet"))
                .verifyComplete();

        verifyNoInteractions(organisasjonConsumer, kodeverkConsumer);
    }

    @Test
    void shouldAcceptValidOrdinaryAndMaritimeEmployment() {
        stubKodeverk();
        when(organisasjonConsumer.hentOrganisasjonFraMiljoe(ORGNUMMER)).thenReturn(Mono.just(Map.of(
                "q1", organisasjon("BEDR"), "q2", organisasjon("AAFY"))));
        var maritimt = arbeidsforholdMedOrganisasjon(ORGNUMMER);
        maritimt.setArbeidsforholdstype(MARITIMT);
        maritimt.setFartoy(List.of(RsFartoy.builder().fartsomraade("innenriks").skipsregister("NOR").skipstype("last").build()));

        StepVerifier.create(aaregClient.valider(bestilling(Set.of("q1", "q2"),
                        arbeidsforholdMedOrganisasjon(ORGNUMMER), maritimt)))
                .verifyComplete();

        verify(organisasjonConsumer).hentOrganisasjonFraMiljoe(ORGNUMMER);
    }

    @Test
    void shouldReportMissingRequiredEmploymentFields() {
        stubKodeverk();

        assertValidationErrors(bestilling(Set.of(ENV), new RsAareg()),
                "Arbeidsforhold mangler ansettelsesPeriode.fom.",
                "Arbeidsforhold mangler arbeidsgiver.",
                "Arbeidsforhold mangler arbeidsforholdstype.",
                "Arbeidsforhold mangler arbeidsavtale.");
        verifyNoInteractions(organisasjonConsumer);
    }

    @Test
    void shouldReportInvalidEmploymentAndVesselCodes() {
        stubKodeverk();
        var arbeidsforhold = arbeidsforholdMedOrganisasjon(" ");
        arbeidsforhold.setArbeidsforholdstype("ukjentType");
        arbeidsforhold.setArbeidsavtale(RsArbeidsavtale.builder().yrke("ukjentYrke").build());
        arbeidsforhold.setFartoy(List.of(RsFartoy.builder()
                .fartsomraade("ukjentOmraade").skipsregister("ukjentRegister").skipstype("ukjentSkip").build()));

        assertValidationErrors(bestilling(Set.of(ENV), arbeidsforhold),
                "Arbeidsgiver mangler orgnummer.",
                "Arbeidsforholdstype ukjentType finnes ikke i kodeverk \"Arbeidsforholdstyper\".",
                "Yrke ukjentYrke finnes ikke i kodeverket \"Yrker\".",
                "Fartsområde ukjentOmraade finnes ikke i kodeverket \"Fartsområder\".",
                "Skipsregister ukjentRegister finnes ikke i kodeverket \"Skipsregistre\".",
                "Skipstype ukjentSkip finnes ikke i kodeverket \"Skipstyper\".");
        verifyNoInteractions(organisasjonConsumer);
    }

    @Test
    void shouldRequireVesselAndVesselFieldsForMaritimeEmployment() {
        stubKodeverk();
        var arbeidsforhold = arbeidsforholdMedOrganisasjon(ORGNUMMER);
        arbeidsforhold.setArbeidsgiver(RsAktoerPerson.builder().ident(IDENT).build());
        arbeidsforhold.setArbeidsforholdstype(MARITIMT);
        arbeidsforhold.setArbeidsavtale(RsArbeidsavtale.builder().build());

        assertValidationErrors(bestilling(Set.of(ENV), arbeidsforhold),
                "Arbeidsforhold mangler yrke.",
                "Maritimt arbeidsforhold mangler fartøy.");

        arbeidsforhold.setFartoy(List.of(RsFartoy.builder().build()));
        assertValidationErrors(bestilling(Set.of(ENV), arbeidsforhold),
                "Arbeidsforhold mangler yrke.",
                "Arbeidsforhold mangler fartøy.fartsområde.",
                "Arbeidsforhold mangler fartøy.skipsregister.",
                "Arbeidsforhold mangler fartøy.skipstype.");
        verifyNoInteractions(organisasjonConsumer);
    }

    @Test
    void shouldDistinguishMissingOrganizationsEnvironmentsAndOrganizationTypes() {
        stubKodeverk();
        var ukjentOrgnummer = "333333333";
        when(organisasjonConsumer.hentOrganisasjonFraMiljoe(ukjentOrgnummer)).thenReturn(Mono.empty());
        when(organisasjonConsumer.hentOrganisasjonFraMiljoe(ORGNUMMER))
                .thenReturn(Mono.just(Map.of("q1", OrganisasjonFraMiljoeDTO.builder().build())));

        assertValidationErrors(bestilling(Set.of("q1", "q2"),
                        arbeidsforholdMedOrganisasjon(ukjentOrgnummer), arbeidsforholdMedOrganisasjon(ORGNUMMER)),
                "Arbeidsgiver med orgnummer 333333333 finnes ikke i noen miljøer.",
                "Arbeidsgiver med orgnummer 222222222 finnes ikke i miljøene [q2].",
                "Arbeidsgiver med orgnummer 222222222 mangler enhetstype i miljø q1.");
    }

    @Test
    void shouldReportActualEmployerTypeForEachMismatchingOrganizationAndEnvironment() {
        var annetOrgnummer = "333333333";
        stubKodeverk();
        when(organisasjonConsumer.hentOrganisasjonFraMiljoe(ORGNUMMER)).thenReturn(Mono.just(Map.of(
                "q1", organisasjon("BEDR"), "q2", organisasjon("AS"), "q4", organisasjon("ENK"))));
        when(organisasjonConsumer.hentOrganisasjonFraMiljoe(annetOrgnummer)).thenReturn(Mono.just(Map.of(
                "q1", organisasjon("KOMM"), "q2", organisasjon("AAFY"))));

        assertValidationErrors(bestilling(Set.of("q1", "q2"),
                        arbeidsforholdMedOrganisasjon(ORGNUMMER), arbeidsforholdMedOrganisasjon(annetOrgnummer)),
                "Arbeidsgiver med orgnummer 222222222 har enhetstype AS i miljø q2. Forventet BEDR eller AAFY.",
                "Arbeidsgiver med orgnummer 333333333 har enhetstype KOMM i miljø q1. Forventet BEDR eller AAFY.");
    }

    private void assertValidationErrors(RsDollyUtvidetBestilling bestilling, String... expectedErrors) {
        StepVerifier.create(aaregClient.valider(bestilling))
                .assertNext(status -> assertThatList(status.lines().toList()).containsExactlyInAnyOrder(expectedErrors))
                .verifyComplete();
    }

    private void stubKodeverk() {
        when(kodeverkConsumer.getKodeverkByName("Arbeidsforholdstyper"))
                .thenReturn(Mono.just(Map.of(ORDINAERT, "Ordinært", MARITIMT, "Maritimt")));
        when(kodeverkConsumer.getKodeverkByName("Yrker")).thenReturn(Mono.just(Map.of(YRKE, "Yrke")));
        when(kodeverkConsumer.getKodeverkByName("Fartsområder")).thenReturn(Mono.just(Map.of("innenriks", "Innenriks")));
        when(kodeverkConsumer.getKodeverkByName("Skipsregistre")).thenReturn(Mono.just(Map.of("NOR", "NOR")));
        when(kodeverkConsumer.getKodeverkByName("Skipstyper")).thenReturn(Mono.just(Map.of("last", "Last")));
    }

    private static RsDollyUtvidetBestilling bestilling(Set<String> miljoer, RsAareg... arbeidsforhold) {
        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setEnvironments(miljoer);
        bestilling.setAareg(List.of(arbeidsforhold));
        return bestilling;
    }

    private static OrganisasjonFraMiljoeDTO organisasjon(String enhetstype) {
        return OrganisasjonFraMiljoeDTO.builder().enhetstype(enhetstype).build();
    }

    private static RsAareg arbeidsforholdMedOrganisasjon(String orgnummer) {
        return RsAareg.builder()
                .arbeidsgiver(RsOrganisasjon.builder().orgnummer(orgnummer).build())
                .ansettelsesPeriode(RsAnsettelsesPeriode.builder().fom(LocalDateTime.of(2025, 1, 1, 0, 0)).build())
                .arbeidsforholdstype(ORDINAERT)
                .arbeidsavtale(RsArbeidsavtale.builder().yrke(YRKE).build())
                .build();
    }

    private static ArbeidsforholdRespons buildArbeidsforhold(boolean isOrgnummer, String arbeidsforholdId) {

        return ArbeidsforholdRespons.builder()
                .arbeidsforhold(Arbeidsforhold.builder()
                        .arbeidsforholdId("1")
                        .build())
                .miljoe(ENV)
                .eksisterendeArbeidsforhold(singletonList(
                        Arbeidsforhold.builder()
                                .arbeidstaker(Person.builder()
                                        .offentligIdent(IDENT)
                                        .build())
                                .arbeidsgiver(isOrgnummer ?
                                        Organisasjon.builder()
                                                .organisasjonsnummer(ORGNUMMER)
                                                .build() :
                                        Person.builder()
                                                .offentligIdent(IDENT)
                                                .build())
                                .arbeidsavtaler(singletonList(OrdinaerArbeidsavtale.builder()
                                        .yrke("121232")
                                        .arbeidstidsordning("nada")
                                        .build()))
                                .type("ordinaert")
                                .arbeidsforholdId(arbeidsforholdId)
                                .isOppdatering(true)
                                .build()))
                .build();
    }

    @Test
    void gjenopprettArbeidsforhold_intetTidligereArbeidsforholdFinnes_OK() {

        val request = RsDollyBestillingRequest.builder()
                .aareg(singletonList(RsAareg.builder().build()))
                .environments(singleton(ENV))
                .build();
        aaregClient.gjenopprett(request,
                        DollyPerson.builder().ident(IDENT)
                                .build(), bestillingProgress)
                .subscribe(_ ->
                        verify(aaregConsumer).opprettArbeidsforhold(any(Arbeidsforhold.class), eq(ENV)));
    }

    @Test
    void gjenopprettArbeidsforhold_rbeidsforholdMedUUIDFinnes_OK() {

        when(applicationConfig.getClientTimeout()).thenReturn(30L);
        val request = RsDollyBestillingRequest.builder()
                .aareg(singletonList(RsAareg.builder()
                        .arbeidsgiver(RsAktoerPerson.builder().ident(IDENT).build())
                        .build()))
                .environments(singleton(ENV))
                .build();

        when(aaregConsumer.hentArbeidsforhold(IDENT, ENV))
                .thenReturn(Mono.just(
                        buildArbeidsforhold(false, "de64eff1-0b7b-4998-8130-b1bec53a445f")));
        when(mapperFacade.map(any(), eq(Arbeidsforhold.class), any()))
                .thenReturn(buildArbeidsforhold(false, ("1")).getEksisterendeArbeidsforhold().getFirst());
        when(transactionHelperService.persister(any(), any(), any(), any())).thenReturn(Mono.just(bestillingProgress));
        when(transactionHelperService.persister(any(), any(RsDollyUtvidetBestilling.class))).thenReturn(Mono.empty());

        StepVerifier.create(aaregClient.gjenopprett(request,
                        DollyPerson.builder().ident(IDENT)
                                .build(), bestillingProgress))
                .assertNext(_ -> {
                    verify(transactionHelperService, times(2))
                            .persister(any(BestillingProgress.class), any(), any(), statusCaptor.capture());
                    assertThat(statusCaptor.getAllValues().get(0), is(equalTo("q2:Info= Oppretting startet mot AAREG ...")));
                    assertThat(statusCaptor.getAllValues().get(1), is(equalTo("q2: arbforhold=1$OK")));
                })
                .verifyComplete();
    }

    @Test
    void gjenopprettArbeidsforhold_tidligereArbeidsforholdFinnesAktoerPerson_returnsOK() {

        when(applicationConfig.getClientTimeout()).thenReturn(30L);
        val request = RsDollyBestillingRequest.builder()
                .aareg(singletonList(RsAareg.builder()
                        .arbeidsgiver(RsAktoerPerson.builder().ident(IDENT).build())
                        .arbeidsforholdId("1")
                        .build()))
                .environments(singleton(ENV))
                .build();

        when(aaregConsumer.hentArbeidsforhold(IDENT, ENV))
                .thenReturn(Mono.just(
                        buildArbeidsforhold(false, "1")));
        when(aaregConsumer.endreArbeidsforhold(any(Arbeidsforhold.class), eq(ENV)))
                .thenReturn(Flux.just(buildArbeidsforhold(true, "1")));
        when(mapperFacade.map(any(), eq(Arbeidsforhold.class), any()))
                .thenReturn(buildArbeidsforhold(false, ("1")).getEksisterendeArbeidsforhold().getFirst());
        when(transactionHelperService.persister(any(), any(), any(), any())).thenReturn(Mono.just(bestillingProgress));
        when(transactionHelperService.persister(any(), any(RsDollyUtvidetBestilling.class))).thenReturn(Mono.empty());

        StepVerifier.create(aaregClient.gjenopprett(request,
                        DollyPerson.builder().ident(IDENT)
                                .build(), bestillingProgress))
                .assertNext(_ -> {
                    verify(transactionHelperService, times(2))
                            .persister(any(BestillingProgress.class), any(), any(), statusCaptor.capture());
                    assertThat(statusCaptor.getAllValues().get(0), is(equalTo("q2:Info= Oppretting startet mot AAREG ...")));
                    assertThat(statusCaptor.getAllValues().get(1), is(equalTo("q2: arbforhold=1$OK")));
                })
                .verifyComplete();
    }

    @Test
    void gjenopprettArbeidsforhold_tidligereArbeidsforholdFinnesAktoerOrganisasjon_returnsOK() {

        when(applicationConfig.getClientTimeout()).thenReturn(30L);
        val request = RsDollyBestillingRequest.builder()
                .aareg(singletonList(RsAareg.builder()
                        .arbeidsgiver(RsOrganisasjon.builder().orgnummer(ORGNUMMER).build())
                        .arbeidsforholdId("1")
                        .isOppdatering(true)
                        .build()))
                .environments(singleton(ENV))
                .build();

        when(aaregConsumer.hentArbeidsforhold(IDENT, ENV))
                .thenReturn(Mono.just(buildArbeidsforhold(true, "1")));
        when(aaregConsumer.endreArbeidsforhold(any(Arbeidsforhold.class), eq(ENV)))
                .thenReturn(Flux.just(buildArbeidsforhold(true, "1")));
        when(mapperFacade.map(any(), eq(Arbeidsforhold.class), any()))
                .thenReturn(buildArbeidsforhold(true, "1").getEksisterendeArbeidsforhold().getFirst());
        when(transactionHelperService.persister(any(), any(), any(), any())).thenReturn(Mono.just(bestillingProgress));
        when(transactionHelperService.persister(any(), any(RsDollyUtvidetBestilling.class))).thenReturn(Mono.empty());


        StepVerifier.create(aaregClient.gjenopprett(request, DollyPerson.builder().ident(IDENT)
                        .build(), bestillingProgress))
                .assertNext(_ -> {
                    verify(transactionHelperService, times(2))
                            .persister(any(BestillingProgress.class), any(), any(), statusCaptor.capture());
                    assertThat(statusCaptor.getAllValues().get(0), is(equalTo("q2:Info= Oppretting startet mot AAREG ...")));
                    assertThat(statusCaptor.getAllValues().get(1), is(equalTo("q2: arbforhold=1$OK")));
                })
                .verifyComplete();
    }
}