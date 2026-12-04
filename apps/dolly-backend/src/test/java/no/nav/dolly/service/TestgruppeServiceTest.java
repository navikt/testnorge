package no.nav.dolly.service;

import ma.glasnost.orika.MapperFacade;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.consumer.brukerservice.BrukerServiceConsumer;
import no.nav.dolly.consumer.brukerservice.dto.BrukereDTO;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.dolly.domain.jpa.BrukerFavoritter;
import no.nav.dolly.domain.jpa.Testgruppe;
import no.nav.dolly.domain.jpa.Testident;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.GruppeFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.dolly.exceptions.NotFoundException;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.BrukerFavoritterRepository;
import no.nav.dolly.repository.BrukerRepository;
import no.nav.dolly.repository.IdentRepository;
import no.nav.dolly.repository.TestgruppeRepository;
import no.nav.dolly.repository.TransaksjonMappingRepository;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static java.util.Collections.singletonList;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TestgruppeServiceTest {

    private static final String BRUKERID = "123";
    private static final long GROUP_ID = 1L;

    @Mock
    private TestgruppeRepository testgruppeRepository;

    @Mock
    private TransaksjonMappingRepository transaksjonMappingRepository;

    @Mock
    private BrukerService brukerService;

    @Mock
    private BestillingService bestillingService;

    @Mock
    private BestillingRepository bestillingRepository;

    @Mock
    private BrukerServiceConsumer brukerServiceConsumer;

    @Mock
    private BrukerRepository brukerRepository;

    @Mock
    private IdentRepository identRepository;

    @Mock
    private PersonService personService;

    @Mock
    private MapperFacade mapperFacade;

    @Mock
    private BrukerFavoritterRepository brukerFavoritterRepository;

    @InjectMocks
    private TestgruppeService testgruppeService;

    @Test
    void opprettTestgruppe_HappyPath() {

        var rsTestgruppe = RsOpprettEndreTestgruppe.builder()
                .hensikt("hensikt")
                .navn("navn")
                .build();
        var bruker = Bruker.builder()
                .id(123L)
                .brukerId(BRUKERID)
                .build();

        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(bruker));
        when(testgruppeRepository.save(any(Testgruppe.class))).thenReturn(Mono.just(new Testgruppe()));

        StepVerifier.create(testgruppeService.opprettTestgruppe(rsTestgruppe))
                .assertNext(testgruppe -> {
                    assertThat(testgruppe, is(notNullValue()));

                    var testgruppeCaptor = ArgumentCaptor.forClass(Testgruppe.class);
                    verify(testgruppeRepository).save(testgruppeCaptor.capture());
                    assertThat(testgruppeCaptor.getValue().getOpprettetAv(), is(bruker));
                    assertThat(testgruppeCaptor.getValue().getOpprettetAvId(), is(bruker.getId()));
                    assertThat(testgruppeCaptor.getValue().getSistEndretAv(), is(bruker));
                    assertThat(testgruppeCaptor.getValue().getSistEndretAvId(), is(bruker.getId()));
                    assertThat(testgruppeCaptor.getValue().getHensikt(), is(rsTestgruppe.getHensikt()));
                    assertThat(testgruppeCaptor.getValue().getNavn(), is(rsTestgruppe.getNavn()));
                })
                .verifyComplete();
    }

    @Test
    void fetchTestgruppeById_KasterExceptionHvisGruppeIkkeErFunnet() {

        when(testgruppeRepository.findById(GROUP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(testgruppeService.fetchTestgruppeById(GROUP_ID))
                .expectError(NotFoundException.class)
                .verify();
    }

    @Test
    void fetchTestgruppeById_returnererGruppeHvisGruppeMedIdFinnes() {

        var testgruppe = Testgruppe.builder().id(GROUP_ID).build();
        when(testgruppeRepository.findById(GROUP_ID)).thenReturn(Mono.just(testgruppe));

        StepVerifier.create(testgruppeService.fetchTestgruppeById(GROUP_ID))
                .assertNext(gruppe -> assertThat(gruppe, is(testgruppe)))
                .verifyComplete();
    }

    @Test
    void fetchPaginertTestgruppeById_filtrererUgyldigeBrukerIder() {

        var bruker = Bruker.builder()
                .id(123L)
                .brukerId(BRUKERID)
                .brukertype(BrukerType.BANKID)
                .build();
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(bruker));
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(BRUKERID))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(Arrays.asList(null, "", " ", BRUKERID, BRUKERID))
                        .build()));
        when(testgruppeRepository.findByOpprettetAv_BrukerIdIn(
                List.of(BRUKERID), Pageable.unpaged())).thenReturn(Flux.empty());

        StepVerifier.create(testgruppeService.fetchPaginertTestgruppeById(GROUP_ID, 0, 10, null, null))
                .expectError(NotFoundException.class)
                .verify();

        verify(testgruppeRepository).findByOpprettetAv_BrukerIdIn(
                List.of(BRUKERID), Pageable.unpaged());
    }

    @Test
    void fetchPaginertTestgruppeById_unngaarRepositorykallNaarBrukerlistenErTom() {

        var bruker = Bruker.builder()
                .id(123L)
                .brukerId(BRUKERID)
                .brukertype(BrukerType.BANKID)
                .build();
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(bruker));
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(BRUKERID))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(Arrays.asList(null, "", " "))
                        .build()));

        StepVerifier.create(testgruppeService.fetchPaginertTestgruppeById(GROUP_ID, 0, 10, null, null))
                .expectError(NotFoundException.class)
                .verify();

        verify(testgruppeRepository, never())
                .findByOpprettetAv_BrukerIdIn(any(), any());
    }

    @Test
    void getAllTestgrupper_returnererTomSideNaarBankIdBrukereErUgyldige() {

        var bruker = bankIdBruker();
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(bruker));
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(BRUKERID))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(Arrays.asList(null, "", " "))
                        .build()));
        stubTomTestgruppeSide(bruker);

        StepVerifier.create(testgruppeService.getAllTestgrupper(0, 10))
                .assertNext(side -> {
                    org.assertj.core.api.Assertions.assertThat(side.getContents()).isEmpty();
                    org.assertj.core.api.Assertions.assertThat(side.getAntallElementer()).isZero();
                    org.assertj.core.api.Assertions.assertThat(side.getAntallPages()).isZero();
                })
                .verifyComplete();

        verify(testgruppeRepository, never())
                .findByOpprettetAv_BrukerIdIn(any(), any());
        verify(testgruppeRepository, never())
                .countByOpprettetAv_BrukerIdIn(any());
    }

    @Test
    void getAllTestgrupper_filtrererBankIdBrukereFoerRepositorykall() {

        var bruker = bankIdBruker();
        var testgruppe = Testgruppe.builder().id(GROUP_ID).build();
        var gyldigeBrukere = List.of(BRUKERID);
        var pageRequest = PageRequest.of(0, 10, Sort.by("id").descending());
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(bruker));
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(BRUKERID))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(Arrays.asList(null, "", BRUKERID, BRUKERID))
                        .build()));
        when(testgruppeRepository.findByOpprettetAv_BrukerIdIn(gyldigeBrukere, pageRequest))
                .thenReturn(Flux.just(testgruppe));
        when(testgruppeRepository.countByOpprettetAv_BrukerIdIn(gyldigeBrukere))
                .thenReturn(Mono.just(1L));
        stubTestgruppeSide(bruker, testgruppe);

        StepVerifier.create(testgruppeService.getAllTestgrupper(0, 10))
                .assertNext(side -> {
                    org.assertj.core.api.Assertions.assertThat(side.getContents()).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(side.getAntallElementer()).isEqualTo(1L);
                })
                .verifyComplete();

        verify(testgruppeRepository)
                .findByOpprettetAv_BrukerIdIn(gyldigeBrukere, pageRequest);
        verify(testgruppeRepository)
                .countByOpprettetAv_BrukerIdIn(gyldigeBrukere);
    }

    @Test
    void getTestgruppeByBrukerId_returnererTomSideNaarBankIdBrukereErUgyldige() {

        var bruker = bankIdBruker();
        when(brukerService.fetchOrCreateBruker(null)).thenReturn(Mono.just(bruker));
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(BRUKERID))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(Arrays.asList(null, "", " "))
                        .build()));
        stubTomTestgruppeSide(bruker);

        StepVerifier.create(testgruppeService.getTestgruppeByBrukerId(0, 10, null))
                .assertNext(side -> {
                    org.assertj.core.api.Assertions.assertThat(side.getContents()).isEmpty();
                    org.assertj.core.api.Assertions.assertThat(side.getAntallElementer()).isZero();
                })
                .verifyComplete();

        verify(testgruppeRepository, never())
                .findByOpprettetAv_BrukerIdIn(any(), any());
        verify(testgruppeRepository, never())
                .countByOpprettetAv_BrukerIdIn(any());
    }

    @Test
    void getTestgruppeByBrukerId_filtrererBankIdBrukereFoerRepositorykall() {

        var bruker = bankIdBruker();
        var testgruppe = Testgruppe.builder().id(GROUP_ID).build();
        var gyldigeBrukere = List.of(BRUKERID);
        var pageRequest = PageRequest.of(0, 10, Sort.by("id").descending());
        when(brukerService.fetchOrCreateBruker(null)).thenReturn(Mono.just(bruker));
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(BRUKERID))
                .thenReturn(Mono.just(BrukereDTO.builder()
                        .brukere(Arrays.asList(null, " ", BRUKERID, BRUKERID))
                        .build()));
        when(testgruppeRepository.findByOpprettetAv_BrukerIdIn(gyldigeBrukere, pageRequest))
                .thenReturn(Flux.just(testgruppe));
        when(testgruppeRepository.countByOpprettetAv_BrukerIdIn(gyldigeBrukere))
                .thenReturn(Mono.just(1L));
        stubTestgruppeSide(bruker, testgruppe);

        StepVerifier.create(testgruppeService.getTestgruppeByBrukerId(0, 10, null))
                .assertNext(side -> {
                    org.assertj.core.api.Assertions.assertThat(side.getContents()).hasSize(1);
                    org.assertj.core.api.Assertions.assertThat(side.getAntallElementer()).isEqualTo(1L);
                })
                .verifyComplete();

        verify(testgruppeRepository)
                .findByOpprettetAv_BrukerIdIn(gyldigeBrukere, pageRequest);
        verify(testgruppeRepository)
                .countByOpprettetAv_BrukerIdIn(gyldigeBrukere);
    }

    @Test
    void slettGruppeById_deleteBlirKaltMotRepoMedGittId() {

        var testgruppe = Testgruppe.builder().id(GROUP_ID).build();
        when(testgruppeRepository.findById(GROUP_ID)).thenReturn(Mono.just(testgruppe));
        when(transaksjonMappingRepository.deleteByGruppeId(GROUP_ID)).thenReturn(Mono.empty());
        when(bestillingService.slettBestillingerByGruppeId(GROUP_ID)).thenReturn(Mono.empty());
        when(identRepository.findByGruppeId(GROUP_ID, Pageable.unpaged()))
                .thenReturn(Flux.just(new Testident()));
        when(identRepository.deleteByGruppeId(GROUP_ID)).thenReturn(Mono.empty());
        when(brukerRepository.deleteBrukerFavoritterByGroupId(GROUP_ID)).thenReturn(Mono.empty());
        when(testgruppeRepository.deleteById(GROUP_ID)).thenReturn(Mono.empty());
        when(personService.recyclePersoner(any())).thenReturn(Mono.empty());
        when(brukerRepository.deleteBrukerFavoritterByGroupId(GROUP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(testgruppeService.deleteGruppeById(GROUP_ID))
                .expectNextCount(0)
                .verifyComplete();

        verify(testgruppeRepository).findById(GROUP_ID);
        verify(transaksjonMappingRepository).deleteByGruppeId(GROUP_ID);
        verify(bestillingService).slettBestillingerByGruppeId(GROUP_ID);
        verify(identRepository).findByGruppeId(GROUP_ID, Pageable.unpaged());
        verify(identRepository).deleteByGruppeId(GROUP_ID);
        verify(brukerRepository).deleteBrukerFavoritterByGroupId(GROUP_ID);
        verify(personService).recyclePersoner(any());
        verify(testgruppeRepository).deleteById(GROUP_ID);
        verify(brukerRepository).deleteBrukerFavoritterByGroupId(GROUP_ID);
    }

    @Test
    void saveGrupper_kasterExceptionHvisDBConstraintErBrutt() {

        when(testgruppeRepository.save(any(Testgruppe.class))).thenThrow(DataIntegrityViolationException.class);

        StepVerifier.create(testgruppeService.saveGrupper(new HashSet<>(singletonList(new Testgruppe()))))
                .expectError(DataIntegrityViolationException.class)
                .verify();
    }

    @Test
    void oppdaterTestgruppe_sjekkAtDBKalles() {

        var rsOpprettEndreTestgruppe = RsOpprettEndreTestgruppe.builder().hensikt("test").navn("navn").build();
        var opprettetAv = Bruker.builder().id(456L).brukerId("oppretter").build();
        var testgruppe = Testgruppe.builder()
                .id(GROUP_ID)
                .opprettetAvId(opprettetAv.getId())
                .hensikt(rsOpprettEndreTestgruppe.getHensikt())
                .navn(rsOpprettEndreTestgruppe.getNavn())
                .build();
        var bruker = Bruker.builder().id(123L).brukerId(BRUKERID).build();

        when(testgruppeRepository.findById(GROUP_ID)).thenReturn(Mono.just(testgruppe));
        when(brukerService.fetchOrCreateBruker()).thenReturn(Mono.just(bruker));
        when(brukerRepository.findById(opprettetAv.getId())).thenReturn(Mono.just(opprettetAv));
        when(testgruppeRepository.save(any(Testgruppe.class))).thenReturn(Mono.just(testgruppe));
        StepVerifier.create(testgruppeService.oppdaterTestgruppe(GROUP_ID, rsOpprettEndreTestgruppe))
                .assertNext(testgruppe1 -> {
                    assertThat(testgruppe1, is(notNullValue()));

                    var testgruppeCaptor = ArgumentCaptor.forClass(Testgruppe.class);
                    verify(testgruppeRepository).save(testgruppeCaptor.capture());
                    assertThat(testgruppeCaptor.getValue().getSistEndretAv(), is(notNullValue()));
                    assertThat(testgruppeCaptor.getValue().getHensikt(), is(testgruppe.getHensikt()));
                    assertThat(testgruppeCaptor.getValue().getNavn(), is(testgruppe.getNavn()));
                    assertThat(testgruppeCaptor.getValue().getSistEndretAvId(), is(bruker.getId()));
                    assertThat(testgruppeCaptor.getValue().getSistEndretAv(), is(bruker));
                    assertThat(testgruppeCaptor.getValue().getOpprettetAv(), is(opprettetAv));
                    assertThat(testgruppeCaptor.getValue().getOpprettetAvId(), is(opprettetAv.getId()));

                })
                .verifyComplete();
    }

    @Test
    void getTestgrupperAzureBruker_OK() {

        var bruker = Bruker.builder().id(123L).brukerId(BRUKERID).brukertype(BrukerType.AZURE).build();
        var testgruppe = Testgruppe.builder()
                .id(GROUP_ID)
                .hensikt("test")
                .navn("navn")
                .build();

        when(brukerService.fetchOrCreateBruker(any())).thenReturn(Mono.just(bruker));
        when(testgruppeRepository.findByOpprettetAvIdOrderByIdDesc(any(), any())).thenReturn(Flux.just(testgruppe));
        when(testgruppeRepository.countByOpprettetAvId(bruker.getId())).thenReturn(Mono.just(1L));
        when(identRepository.countByGruppeId(testgruppe.getId())).thenReturn(Mono.just(1));
        when(identRepository.countByGruppeIdAndIBruk(testgruppe.getId(), true)).thenReturn(Mono.just(1));
        when(bestillingRepository.countByGruppeId(GROUP_ID)).thenReturn(Mono.just(1));
        when(mapperFacade.map(any(), eq(RsTestgruppe.class), any())).thenReturn(new RsTestgruppe());
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker));
        when(testgruppeRepository.findByOrderByIdDesc(any())).thenReturn(Flux.just(testgruppe));
        when(testgruppeRepository.countBy()).thenReturn(Mono.just(1L));
        when(brukerFavoritterRepository.findByBrukerId(anyLong())).thenReturn(Flux.just(BrukerFavoritter.builder().gruppeId(1L).build()));
        when(testgruppeRepository.findByIdIn(any())).thenReturn(Flux.just(testgruppe));

        StepVerifier.create(testgruppeService.getTestgruppeByBrukerId(0, 10, null))
                .assertNext(testgruppe1 -> {
                    assertThat(testgruppe1, is(notNullValue()));
                    verify(testgruppeRepository).findByOrderByIdDesc(PageRequest.of(0, 10, Sort.by("id").descending()));

                    var contextArgumentCaptor = ArgumentCaptor.forClass(MappingContext.class);
                    verify(mapperFacade, times(2)).map(any(), any(), contextArgumentCaptor.capture());
                    assertThat(contextArgumentCaptor.getValue().getProperty("bruker"), is(bruker));
                    assertThat(contextArgumentCaptor.getValue().getProperty("antallIdenter"), is(1));
                    assertThat(contextArgumentCaptor.getValue().getProperty("antallBestillinger"), is(1));
                    assertThat(contextArgumentCaptor.getValue().getProperty("antallIBruk"), is(1));
                })
                .verifyComplete();
    }

    @Test
    void getTestgrupperBankIdBruker_OK() {

        var bruker = Bruker.builder().id(123L).brukerId(BRUKERID).brukertype(BrukerType.BANKID).build();
        var testgruppe = Testgruppe.builder()
                .id(GROUP_ID)
                .hensikt("test")
                .navn("navn")
                .build();

        when(brukerService.fetchOrCreateBruker(anyString())).thenReturn(Mono.just(bruker));
        when(testgruppeRepository.findByOpprettetAvIdOrderByIdDesc(any(), any())).thenReturn(Flux.just(testgruppe));
        when(testgruppeRepository.countByOpprettetAvId(bruker.getId())).thenReturn(Mono.just(1L));
        when(identRepository.countByGruppeId(testgruppe.getId())).thenReturn(Mono.just(1));
        when(identRepository.countByGruppeIdAndIBruk(testgruppe.getId(), true)).thenReturn(Mono.just(1));
        when(bestillingRepository.countByGruppeId(GROUP_ID)).thenReturn(Mono.just(1));
        when(mapperFacade.map(any(), eq(RsTestgruppe.class), any())).thenReturn(new RsTestgruppe());
        when(brukerServiceConsumer.getKollegaerIOrganisasjon(bruker.getBrukerId())).thenReturn(Mono.just(BrukereDTO.builder()
                .brukere(List.of(bruker.getBrukerId()))
                .build()));
        when(testgruppeRepository.findByOpprettetAvIdOrderByIdDesc(any(), any()))
                .thenReturn(Flux.just(testgruppe));
        when(testgruppeRepository.countByOpprettetAvId(any())).thenReturn(Mono.just(1L));
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker));
        when(brukerFavoritterRepository.findByBrukerId(anyLong())).thenReturn(Flux.just(BrukerFavoritter.builder().gruppeId(1L).build()));
        when(testgruppeRepository.findByIdIn(any())).thenReturn(Flux.just(testgruppe));

        StepVerifier.create(testgruppeService.getTestgruppeByBrukerId(0, 10, "123"))
                .assertNext(testgruppe1 -> {

                    assertThat(testgruppe1, is(notNullValue()));
                    verify(testgruppeRepository).findByOpprettetAvIdOrderByIdDesc(any(), any());
                    verify(testgruppeRepository).countByOpprettetAvId(any());

                    var contextArgumentCaptor = ArgumentCaptor.forClass(MappingContext.class);
                    verify(mapperFacade, times(2)).map(any(), any(), contextArgumentCaptor.capture());
                    assertThat(contextArgumentCaptor.getValue().getProperty("bruker"), is(bruker));
                    assertThat(contextArgumentCaptor.getValue().getProperty("antallIdenter"), is(1));
                    assertThat(contextArgumentCaptor.getValue().getProperty("antallBestillinger"), is(1));
                    assertThat(contextArgumentCaptor.getValue().getProperty("antallIBruk"), is(1));
                })
                .verifyComplete();
    }

    @Test
    void fetchGruppeByFragment_shouldSearchByIdWhenFragmentIsNumeric() {

        var fragment1 = new GruppeFragment(1L, "Testgruppe A");
        when(testgruppeRepository.findByIdAndNavnAndBrukere(eq("1"), eq(""), any(String[].class)))
                .thenReturn(Flux.just(fragment1));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("1", ""))
                .assertNext(result -> {
                    assertThat(result.getId(), is(1L));
                    assertThat(result.getNavn(), is("Testgruppe A"));
                })
                .verifyComplete();

        verify(testgruppeRepository).findByIdAndNavnAndBrukere(eq("1"), eq(""), any(String[].class));
    }

    @Test
    void fetchGruppeByFragment_shouldSearchByNameWhenFragmentIsText() {

        var fragment1 = new GruppeFragment(2L, "Testgruppe B");
        when(testgruppeRepository.findByIdAndNavnAndBrukere(eq(""), eq("Test"), any(String[].class)))
                .thenReturn(Flux.just(fragment1));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("Test", ""))
                .assertNext(result -> {
                    assertThat(result.getId(), is(2L));
                    assertThat(result.getNavn(), is("Testgruppe B"));
                })
                .verifyComplete();

        verify(testgruppeRepository).findByIdAndNavnAndBrukere(eq(""), eq("Test"), any(String[].class));
    }

    @Test
    void fetchGruppeByFragment_shouldSearchByBothIdAndNameWhenFragmentContainsBoth() {

        var fragment1 = new GruppeFragment(5L, "Min gruppe");
        when(testgruppeRepository.findByIdAndNavnAndBrukere(eq("5"), eq("Min"), any(String[].class)))
                .thenReturn(Flux.just(fragment1));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("5 Min", ""))
                .assertNext(result -> {
                    assertThat(result.getId(), is(5L));
                    assertThat(result.getNavn(), is("Min gruppe"));
                })
                .verifyComplete();

        verify(testgruppeRepository).findByIdAndNavnAndBrukere(eq("5"), eq("Min"), any(String[].class));
    }

    @Test
    void fetchGruppeByFragment_shouldReturnEmptyWhenNoResults() {

        when(testgruppeRepository.findByIdAndNavnAndBrukere(eq(""), eq("ukjent"), any(String[].class)))
                .thenReturn(Flux.empty());

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("ukjent", ""))
                .verifyComplete();
    }

    @Test
    void fetchGruppeByFragment_shouldReturnResultsSortedById() {

        var fragment1 = new GruppeFragment(10L, "Gruppe A");
        var fragment2 = new GruppeFragment(20L, "Gruppe B");
        var fragment3 = new GruppeFragment(30L, "Gruppe C");
        when(testgruppeRepository.findByIdAndNavnAndBrukere(eq(""), eq("Gruppe"), any(String[].class)))
                .thenReturn(Flux.just(fragment1, fragment2, fragment3));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("Gruppe", ""))
                .assertNext(result -> assertThat(result.getId(), is(10L)))
                .assertNext(result -> assertThat(result.getId(), is(20L)))
                .assertNext(result -> assertThat(result.getId(), is(30L)))
                .verifyComplete();
    }

    @Test
    void fetchGruppeByFragment_shouldHandleMultipleWordTextSearch() {

        var fragment1 = new GruppeFragment(7L, "Min Test Gruppe");
        when(testgruppeRepository.findByIdAndNavnAndBrukere(eq(""), eq("Min Test"), any(String[].class)))
                .thenReturn(Flux.just(fragment1));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("Min Test", ""))
                .assertNext(result -> {
                    assertThat(result.getId(), is(7L));
                    assertThat(result.getNavn(), is("Min Test Gruppe"));
                })
                .verifyComplete();

        verify(testgruppeRepository).findByIdAndNavnAndBrukere(eq(""), eq("Min Test"), any(String[].class));
    }

    @Test
    void fetchGruppeByFragment_shouldUseBrukerFilterWhenBankIdOrgNrHasBrukere() {

        var fragment1 = new GruppeFragment(1L, "Testgruppe A");
        var brukere = singletonList(BRUKERID);
        when(brukerServiceConsumer.getBrukereIOrganisasjon("orgnr"))
                .thenReturn(Mono.just(new BrukereDTO(brukere)));
        when(testgruppeRepository.findByIdAndNavnAndBrukere("1", "", new String[]{BRUKERID}))
                .thenReturn(Flux.just(fragment1));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("1", "orgnr"))
                .assertNext(result -> assertThat(result.getId(), is(1L)))
                .verifyComplete();

        verify(testgruppeRepository).findByIdAndNavnAndBrukere("1", "", new String[]{BRUKERID});
    }

    @Test
    void fetchGruppeByFragment_shouldNotUseBrukerFilterWhenBankIdOrgNrHasNoBrukere() {

        var fragment1 = new GruppeFragment(1L, "Testgruppe A");
        when(brukerServiceConsumer.getBrukereIOrganisasjon("orgnr"))
                .thenReturn(Mono.just(new BrukereDTO(List.of())));
        when(testgruppeRepository.findByIdAndNavnAndBrukere("1", "", new String[0]))
                .thenReturn(Flux.just(fragment1));

        StepVerifier.create(testgruppeService.fetchGruppeByFragment("1", "orgnr"))
                .assertNext(result -> assertThat(result.getId(), is(1L)))
                .verifyComplete();

        verify(testgruppeRepository).findByIdAndNavnAndBrukere("1", "", new String[0]);
    }

    private Bruker bankIdBruker() {
        return Bruker.builder()
                .id(123L)
                .brukerId(BRUKERID)
                .brukertype(BrukerType.BANKID)
                .build();
    }

    private void stubTomTestgruppeSide(Bruker bruker) {
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker));
        when(brukerFavoritterRepository.findByBrukerId(bruker.getId())).thenReturn(Flux.empty());
        when(testgruppeRepository.findByIdIn(List.of())).thenReturn(Flux.empty());
    }

    private void stubTestgruppeSide(Bruker bruker, Testgruppe testgruppe) {
        when(brukerRepository.findAll()).thenReturn(Flux.just(bruker));
        when(brukerFavoritterRepository.findByBrukerId(bruker.getId())).thenReturn(Flux.empty());
        when(testgruppeRepository.findByIdIn(List.of())).thenReturn(Flux.empty());
        when(identRepository.countByGruppeId(testgruppe.getId())).thenReturn(Mono.just(1));
        when(bestillingRepository.countByGruppeId(testgruppe.getId())).thenReturn(Mono.just(1));
        when(identRepository.countByGruppeIdAndIBruk(testgruppe.getId(), true)).thenReturn(Mono.just(0));
        when(mapperFacade.map(eq(testgruppe), eq(RsTestgruppe.class), any()))
                .thenReturn(new RsTestgruppe());
    }
}