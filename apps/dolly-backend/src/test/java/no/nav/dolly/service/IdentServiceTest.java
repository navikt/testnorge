package no.nav.dolly.service;

import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.domain.dto.TestidentDTO;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;
import no.nav.dolly.domain.jpa.Testident;
import no.nav.dolly.repository.BestillingProgressRepository;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.IdentRepository;
import no.nav.dolly.repository.TransaksjonMappingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentServiceTest {

    private static final String STANDARD_IDENTER_1 = "en";
    private static final Long GRUPPE_ID = 1L;

    @Mock
    private IdentRepository identRepository;

    @Mock
    private TransaksjonMappingRepository transaksjonMappingRepository;

    @Mock
    private BestillingProgressRepository bestillingProgressRepository;

    @Mock
    private BestillingRepository bestillingRepository;

    @Mock
    private MapperFacade mapperFacade;

    @Mock
    private BestillingService bestillingService;

    @Mock
    private PersonService personService;

    @InjectMocks
    private IdentService identService;

    @Test
    void saveIdentTilGruppe_saveAvIdentInnholderInputIdentstringOgTestgruppe() {

        var testident = Testident.builder()
                .ident(STANDARD_IDENTER_1)
                .gruppeId(GRUPPE_ID)
                .master(Identmaster.PDL)
                .build();
        when(identRepository.findByIdent(STANDARD_IDENTER_1)).thenReturn(Mono.empty());
        when(identRepository.save(any())).thenReturn(Mono.just(testident));

        StepVerifier.create(identService.saveIdentTilGruppe(STANDARD_IDENTER_1, 1L, Identmaster.PDLF, null))
                .expectNext(testident)
                .verifyComplete();
    }

    @Test
    void slettTestident_ok() {

        var testident = Testident.builder()
                .ident(STANDARD_IDENTER_1)
                .gruppeId(GRUPPE_ID)
                .master(Identmaster.PDL)
                .build();

        when(mapperFacade.map(any(), any())).thenReturn(new TestidentDTO());
        when(identRepository.findByIdent(STANDARD_IDENTER_1)).thenReturn(Mono.just(testident));
        when(transaksjonMappingRepository.deleteAllByIdent(STANDARD_IDENTER_1)).thenReturn(Mono.empty());
        when(bestillingService.slettBestillingByTestIdent(STANDARD_IDENTER_1)).thenReturn(Mono.empty());
        when(identRepository.deleteTestidentByIdent(STANDARD_IDENTER_1)).thenReturn(Mono.empty());
        when(personService.recyclePersoner(any())).thenReturn(Mono.empty());

        StepVerifier.create(identService.slettTestident(STANDARD_IDENTER_1))
                .expectNextCount(0)
                .verifyComplete();

        verify(identRepository).deleteTestidentByIdent(any());
    }

    @Test
    void getTestidenterFromGruppePaginert_filtrererUgyldigeIdenterOgBestillingIder() {

        var testidentUtenIdent = Testident.builder().id(1L).build();
        var testident = Testident.builder().id(2L).ident(STANDARD_IDENTER_1).build();
        var progressUtenBestilling = BestillingProgress.builder()
                .ident(STANDARD_IDENTER_1)
                .build();
        when(identRepository.findByGruppeId(eq(GRUPPE_ID), any(Pageable.class)))
                .thenReturn(Flux.fromIterable(Arrays.asList(testidentUtenIdent, testident)));
        when(bestillingProgressRepository.findByIdentIn(List.of(STANDARD_IDENTER_1)))
                .thenReturn(Flux.just(progressUtenBestilling));
        when(identRepository.countByGruppeId(GRUPPE_ID)).thenReturn(Mono.just(2));

        StepVerifier.create(identService.getTestidenterFromGruppePaginert(
                        GRUPPE_ID, 0, 10, null, null))
                .assertNext(page -> {
                    org.assertj.core.api.Assertions.assertThat(page.getContent())
                            .containsExactly(testidentUtenIdent, testident);
                    org.assertj.core.api.Assertions.assertThat(testident.getBestillingProgress())
                            .containsExactly(progressUtenBestilling);
                })
                .verifyComplete();

        verify(bestillingProgressRepository).findByIdentIn(List.of(STANDARD_IDENTER_1));
        verify(bestillingRepository, never()).findByIdIn(any());
    }
}