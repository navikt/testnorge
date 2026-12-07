package no.nav.dolly.service;

import no.nav.dolly.bestilling.tpsmessagingservice.MiljoerConsumer;
import no.nav.dolly.consumer.brukerservice.BrukerServiceConsumer;
import no.nav.dolly.consumer.brukerservice.dto.BrukereDTO;
import no.nav.dolly.domain.jpa.Bestilling;
import no.nav.dolly.domain.jpa.BestillingKontroll;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.dolly.domain.jpa.Testgruppe;
import no.nav.dolly.domain.jpa.Testident;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.BestillingFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestilling;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.exceptions.NotFoundException;
import no.nav.dolly.repository.BestillingKontrollRepository;
import no.nav.dolly.repository.BestillingProgressRepository;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.IdentRepository;
import no.nav.dolly.repository.TestgruppeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BestillingServiceTest {

    private static final long BEST_ID = 1L;

    @Mock
    private BestillingKontrollRepository bestillingKontrollRepository;

    @Mock
    private BestillingProgressRepository bestillingProgressRepository;

    @Mock
    private BestillingRepository bestillingRepository;

    @Mock
    private BrukerService brukerService;

    @Mock
    private BrukerServiceConsumer brukerServiceConsumer;

    @Mock
    private IdentRepository identRepository;

    @Mock
    private MiljoerConsumer miljoerConsumer;

    @Mock
    private TestgruppeRepository testgruppeRepository;

    @InjectMocks
    private BestillingService bestillingService;

    @Test
    void fetchBestillingByIdKasterExceptionHvisBestillingIkkeFunnet() {

        when(bestillingRepository.findById(BEST_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bestillingService.fetchBestillingById(BEST_ID))
                .expectError(NotFoundException.class)
                .verify();
    }

    @Test
    void fetchBestillingByIdKasterReturnererBestillingHvisBestillingErFunnet() {

        var bestilling = Bestilling.builder().id(BEST_ID).build();
        when(bestillingRepository.findById(any())).thenReturn(Mono.just(bestilling));
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.empty());
        when(brukerService.findById(any())).thenReturn(Mono.just(Bruker.builder().build()));

        StepVerifier.create(bestillingService.fetchBestillingById(BEST_ID))
                .assertNext(bestilling1 -> assertThat(bestilling1, is(bestilling)))
                .verifyComplete();
    }

    @Test
    void saveBestillingByGruppeIdAndAntallIdenterInkludererAlleMiljoerOgIdenterIBestilling() {

        var gruppeId = 1L;
        var gruppe = Testgruppe.builder().id(gruppeId).build();
        var miljoer = Set.of("a1", "b2", "c3", "d4");
        var antallIdenter = 4;

        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(testgruppeRepository.findById(gruppeId)).thenReturn(Mono.just(gruppe));
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(new ArrayList<>(miljoer)));
        when(bestillingRepository.save(any(Bestilling.class))).thenReturn(Mono.just(Bestilling.builder().id(1L)
                .gruppeId(gruppeId)
                .antallIdenter(antallIdenter)
                .miljoer("a1,b2,c3,d4")
                .build()));

        StepVerifier.create(bestillingService.saveBestilling(gruppeId, RsDollyBestilling.builder().environments(miljoer).build(),
                        antallIdenter, null, null, null))
                .assertNext(bestilling -> {
                    assertThat(bestilling.getGruppeId(), is(gruppeId));
                    assertThat(bestilling.getAntallIdenter(), is(antallIdenter));
                    assertThat(
                            Set.of(bestilling.getMiljoer().split(",")),
                            containsInAnyOrder("a1", "b2", "c3", "d4")
                    );
                })
                .verifyComplete();

        verify(bestillingRepository, times(2)).save(any());
    }

    @Test
    void cancelBestilling_OK() {

        var bestilling = Bestilling.builder().id(BEST_ID).build();
        when(bestillingRepository.findByIdAndLock(BEST_ID)).thenReturn(Mono.just(bestilling));
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(bestillingKontrollRepository.findByBestillingId(BEST_ID)).thenReturn(Mono.empty());
        when(bestillingKontrollRepository.save(any())).thenReturn(Mono.just(BestillingKontroll.builder()
                .bestillingId(BEST_ID)
                .stoppet(true)
                .build()));
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.empty());
        when(bestillingRepository.save(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(bestillingService.cancelBestilling(BEST_ID))
                .assertNext(result -> {
                    assertThat(result.getId(), is(BEST_ID));
                    assertThat(result.isFerdig(), is(true));
                    assertThat(result.isStoppet(), is(true));
                })
                .verifyComplete();

        verify(bestillingRepository).findByIdAndLock(BEST_ID);
        verify(bestillingRepository).save(bestilling);
        verify(bestillingKontrollRepository).findByBestillingId(BEST_ID);
        verify(bestillingKontrollRepository).save(any(BestillingKontroll.class));
    }

    @Test
    void shouldRejectCancellationOfCompletedBestilling() {

        var bestilling = Bestilling.builder().id(BEST_ID).ferdig(true).build();
        when(bestillingRepository.findByIdAndLock(BEST_ID)).thenReturn(Mono.just(bestilling));

        StepVerifier.create(bestillingService.cancelBestilling(BEST_ID))
                .expectErrorSatisfies(error ->
                        org.assertj.core.api.Assertions.assertThat(error)
                                .isInstanceOf(DollyFunctionalException.class)
                                .hasMessage("Bestilling %d er allerede ferdigstilt og kan ikke endres"
                                        .formatted(BEST_ID)))
                .verify();

        verify(bestillingRepository).findByIdAndLock(BEST_ID);
        verify(bestillingRepository, never()).save(any());
        verifyNoInteractions(bestillingKontrollRepository, bestillingProgressRepository, brukerService);
    }

    @Test
    void cancelBestilling_NotFound() {

        when(bestillingRepository.findByIdAndLock(BEST_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bestillingService.cancelBestilling(BEST_ID))
                .expectError(NotFoundException.class)
                .verify();

        verify(bestillingRepository, never()).save(any());
        verifyNoInteractions(bestillingKontrollRepository, bestillingProgressRepository, brukerService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"INFO: Oppretter", "info=Venter", "q2:INFO=Venter", "q2:info:Oppretter"})
    void shouldClearInfoStatusesAndSaveOnlyChangedProgressOnce(String status) {

        var bestilling = Bestilling.builder().id(BEST_ID).build();
        var progress = BestillingProgress.builder()
                .id(1L)
                .bestillingId(BEST_ID)
                .aaregStatus(status)
                .pdlForvalterStatus("INFO=Oppretter person")
                .krrstubStatus("OK")
                .build();
        var unchangedProgress = BestillingProgress.builder()
                .id(2L)
                .bestillingId(BEST_ID)
                .aaregStatus("OK")
                .build();
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID))
                .thenReturn(Flux.just(progress, unchangedProgress));
        when(bestillingProgressRepository.save(progress)).thenReturn(Mono.just(progress));

        StepVerifier.create(bestillingService.cleanBestilling(bestilling))
                .assertNext(result -> assertThat(result, sameInstance(bestilling)))
                .verifyComplete();

        assertThat(progress.getAaregStatus(), nullValue());
        assertThat(progress.getPdlForvalterStatus(), nullValue());
        assertThat(progress.getKrrstubStatus(), is("OK"));
        assertThat(unchangedProgress.getAaregStatus(), is("OK"));
        verify(bestillingProgressRepository).save(progress);
        verify(bestillingProgressRepository, times(1)).save(any(BestillingProgress.class));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "OK", "Feil: info: mangler", "q2:OK,info=Venter"})
    void shouldNotSaveProgressWithoutMatchingInfoStatus(String status) {

        var bestilling = Bestilling.builder().id(BEST_ID).build();
        var progress = BestillingProgress.builder()
                .id(1L)
                .bestillingId(BEST_ID)
                .aaregStatus(status)
                .build();
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.just(progress));

        StepVerifier.create(bestillingService.cleanBestilling(bestilling))
                .assertNext(result -> assertThat(result, sameInstance(bestilling)))
                .verifyComplete();

        assertThat(progress.getAaregStatus(), is(status));
        verify(bestillingProgressRepository, never()).save(any(BestillingProgress.class));
    }

    @Test
    void shouldCompleteCleanupWithoutProgress() {

        var bestilling = Bestilling.builder().id(BEST_ID).build();
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.empty());

        StepVerifier.create(bestillingService.cleanBestilling(bestilling))
                .assertNext(result -> assertThat(result, sameInstance(bestilling)))
                .verifyComplete();

        verify(bestillingProgressRepository, never()).save(any(BestillingProgress.class));
    }

    @Test
    void shouldPropagateCleanupSaveFailure() {

        var bestilling = Bestilling.builder().id(BEST_ID).build();
        var progress = BestillingProgress.builder()
                .id(1L)
                .bestillingId(BEST_ID)
                .aaregStatus("INFO: Oppretter")
                .build();
        var failure = new IllegalStateException("Could not save progress");
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.just(progress));
        when(bestillingProgressRepository.save(progress)).thenReturn(Mono.error(failure));

        StepVerifier.create(bestillingService.cleanBestilling(bestilling))
                .expectErrorSatisfies(error -> assertThat(error, sameInstance(failure)))
                .verify();
    }

    @Test
    void createBestillingForGjenopprett_Ok() {

        var miljoe = "q2";
        var gruppeId = 1L;
        var bestilling = Bestilling.builder()
                .id(BEST_ID)
                .miljoer(miljoe)
                .gruppeId(gruppeId)
                .ferdig(true)
                .brukerId(27L)
                .build();

        when(bestillingRepository.findById(BEST_ID)).thenReturn(Mono.just(bestilling));
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.just(BestillingProgress.builder()
                .ident("12345678901")
                .build()));
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(List.of(miljoe)));
        when(bestillingRepository.save(any())).thenReturn(Mono.just(bestilling));
        when(brukerService.findById(any())).thenReturn(Mono.just(Bruker.builder().build()));

        StepVerifier.create(bestillingService.createBestillingForGjenopprettFraBestilling(BEST_ID, miljoe))
                .assertNext(bestilling1 -> {
                    assertThat(bestilling1.getGruppeId(), is(gruppeId));
                    assertThat(bestilling1.getMiljoer(), is(miljoe));
                    assertThat(bestilling1.getBrukerId(), is(27L));
                })
                .verifyComplete();

        verify(bestillingRepository).save(any(Bestilling.class));
    }

    @Test
    void createBestillingForGjenopprett_notFerdig() {

        var miljoe = "q2";
        var gruppeId = 1L;
        var bestilling = Bestilling.builder()
                .id(BEST_ID)
                .gruppeId(gruppeId)
                .ferdig(false)
                .build();

        when(bestillingRepository.findById(BEST_ID)).thenReturn(Mono.just(bestilling));
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.just(BestillingProgress.builder()
                .ident("12345678901")
                .build()));
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(List.of(miljoe)));
        when(brukerService.findById(any())).thenReturn(Mono.just(Bruker.builder().build()));

        StepVerifier.create(bestillingService.createBestillingForGjenopprettFraBestilling(BEST_ID, miljoe))
                .expectError(DollyFunctionalException.class)
                .verify();
    }

    @Test
    void createBestillingForGjenopprett_noTestidenter() {

        var miljoe = "q2";
        var gruppeId = 1L;
        var bestilling = Bestilling.builder()
                .id(BEST_ID)
                .gruppeId(gruppeId)
                .ferdig(true)
                .build();

        when(bestillingRepository.findById(BEST_ID)).thenReturn(Mono.just(bestilling));
        when(bestillingProgressRepository.findAllByBestillingId(BEST_ID)).thenReturn(Flux.empty());
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(List.of(miljoe)));
        when(brukerService.findById(any())).thenReturn(Mono.just(Bruker.builder().build()));

        StepVerifier.create(bestillingService.createBestillingForGjenopprettFraBestilling(BEST_ID, miljoe))
                .expectError(NotFoundException.class)
                .verify();
    }

    @Test
    void shouldSetBestKriterierToEmptyJsonForGjenopprettFraBestilling() {

        var miljoe = "q2";
        var gruppeId = 1L;
        var bestilling = Bestilling.builder()
                .id(BEST_ID)
                .miljoer(miljoe)
                .gruppeId(gruppeId)
                .ferdig(true)
                .brukerId(27L)
                .build();

        when(bestillingRepository.findById(BEST_ID)).thenReturn(Mono.just(bestilling));
        when(bestillingProgressRepository.findAllByBestillingId(any())).thenReturn(Flux.just(BestillingProgress.builder()
                .ident("12345678901")
                .build()));
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(List.of(miljoe)));
        when(bestillingRepository.save(any())).thenReturn(Mono.just(bestilling));
        when(brukerService.findById(any())).thenReturn(Mono.just(Bruker.builder().build()));

        StepVerifier.create(bestillingService.createBestillingForGjenopprettFraBestilling(BEST_ID, miljoe))
                .expectNextCount(1)
                .verifyComplete();

        var captor = ArgumentCaptor.forClass(Bestilling.class);
        verify(bestillingRepository).save(captor.capture());
        assertThat(captor.getValue().getBestKriterier(), is("{}"));
    }

    @Test
    void shouldSetBestKriterierToEmptyJsonForGjenopprettFraIdent() {

        var ident = "12345678901";
        var gruppeId = 1L;
        var miljoe = "q2";
        var testident = Testident.builder()
                .ident(ident)
                .gruppeId(gruppeId)
                .build();
        var savedBestilling = Bestilling.builder()
                .id(BEST_ID)
                .gruppeId(gruppeId)
                .bestKriterier("{}")
                .build();

        when(identRepository.findByIdent(ident)).thenReturn(Mono.just(testident));
        when(identRepository.getBestillingerByIdent(ident)).thenReturn(Flux.empty());
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(List.of(miljoe)));
        when(bestillingRepository.save(any())).thenReturn(Mono.just(savedBestilling));

        StepVerifier.create(bestillingService.createBestillingForGjenopprettFraIdent(ident, List.of(miljoe)))
                .expectNextCount(1)
                .verifyComplete();

        var captor = ArgumentCaptor.forClass(Bestilling.class);
        verify(bestillingRepository).save(captor.capture());
        assertThat(captor.getValue().getBestKriterier(), is("{}"));
    }

    @Test
    void shouldSetBestKriterierToEmptyJsonForGjenopprettFraGruppe() {

        var gruppeId = 1L;
        var miljoe = "q2";
        var testident = Testident.builder()
                .ident("12345678901")
                .gruppeId(gruppeId)
                .build();
        var savedBestilling = Bestilling.builder()
                .id(BEST_ID)
                .gruppeId(gruppeId)
                .bestKriterier("{}")
                .build();

        when(testgruppeRepository.findById(gruppeId)).thenReturn(Mono.just(Testgruppe.builder().id(gruppeId).build()));
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(Bruker.builder().build()));
        when(identRepository.findByGruppeId(eq(gruppeId), any(Pageable.class))).thenReturn(Flux.just(testident));
        when(identRepository.getBestillingerFromGruppe(gruppeId)).thenReturn(Flux.empty());
        when(miljoerConsumer.getMiljoer()).thenReturn(Mono.just(List.of(miljoe)));
        when(bestillingRepository.save(any())).thenReturn(Mono.just(savedBestilling));

        StepVerifier.create(bestillingService.createBestillingForGjenopprettFraGruppe(gruppeId, miljoe))
                .expectNextCount(1)
                .verifyComplete();

        var captor = ArgumentCaptor.forClass(Bestilling.class);
        verify(bestillingRepository).save(captor.capture());
        assertThat(captor.getValue().getBestKriterier(), is("{}"));
    }

    @Test
    void shouldSearchForBestillingById() {

        var fragment = new BestillingFragment(BEST_ID, "Testgruppe");
        when(bestillingRepository.findByIdAndGruppeNavnAndBrukere(eq("1"), eq(""), any(String[].class)))
                .thenReturn(Flux.just(fragment));

        StepVerifier.create(bestillingService.fetchBestillingByFragment("1", null))
                .expectNext(fragment)
                .verifyComplete();

        verify(bestillingRepository).findByIdAndGruppeNavnAndBrukere(eq("1"), eq(""), any(String[].class));
    }

    @Test
    void shouldSearchForBestillingByGroupName() {

        var fragment = new BestillingFragment(BEST_ID, "Min testgruppe");
        when(bestillingRepository.findByIdAndGruppeNavnAndBrukere(eq(""), eq("Min testgruppe"), any(String[].class)))
                .thenReturn(Flux.just(fragment));

        StepVerifier.create(bestillingService.fetchBestillingByFragment("Min testgruppe", ""))
                .expectNext(fragment)
                .verifyComplete();

        verify(bestillingRepository)
                .findByIdAndGruppeNavnAndBrukere(eq(""), eq("Min testgruppe"), any(String[].class));
    }

    @Test
    void shouldSearchForBestillingByIdAndGroupName() {

        var fragment = new BestillingFragment(BEST_ID, "Min testgruppe");
        when(bestillingRepository.findByIdAndGruppeNavnAndBrukere(eq("1"), eq("Min testgruppe"),
                any(String[].class))).thenReturn(Flux.just(fragment));

        StepVerifier.create(bestillingService.fetchBestillingByFragment("1 Min testgruppe", null))
                .expectNext(fragment)
                .verifyComplete();

        verify(bestillingRepository)
                .findByIdAndGruppeNavnAndBrukere(eq("1"), eq("Min testgruppe"), any(String[].class));
    }

    @Test
    void shouldRestrictSearchToUsersInBankIdOrganization() {

        var fragment = new BestillingFragment(BEST_ID, "Testgruppe");
        var brukerIds = List.of("bruker1", "bruker2");
        when(brukerServiceConsumer.getBrukereIOrganisasjon("123456789"))
                .thenReturn(Mono.just(new BrukereDTO(brukerIds)));
        when(bestillingRepository.findByIdAndGruppeNavnAndBrukere("", "Testgruppe",
                new String[]{"bruker1", "bruker2"})).thenReturn(Flux.just(fragment));

        StepVerifier.create(bestillingService.fetchBestillingByFragment("Testgruppe", "123456789"))
                .expectNext(fragment)
                .verifyComplete();

        verify(bestillingRepository).findByIdAndGruppeNavnAndBrukere("", "Testgruppe",
                new String[]{"bruker1", "bruker2"});
    }
}
