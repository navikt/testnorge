package no.nav.dolly.service;

import lombok.RequiredArgsConstructor;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.pdldata.PdlDataConsumer;
import no.nav.dolly.consumer.brukerservice.BrukerServiceConsumer;
import no.nav.dolly.consumer.brukerservice.dto.BrukereDTO;
import no.nav.dolly.domain.dto.TestidentDTO;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.dolly.domain.jpa.BrukerFavoritter;
import no.nav.dolly.domain.jpa.Testgruppe;
import no.nav.dolly.domain.jpa.Testident;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.GruppeFragment;
import no.nav.dolly.domain.resultset.entity.testgruppe.RsLockTestgruppe;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.exceptions.NotFoundException;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.BrukerFavoritterRepository;
import no.nav.dolly.repository.BrukerRepository;
import no.nav.dolly.repository.IdentRepository;
import no.nav.dolly.repository.TestgruppeRepository;
import no.nav.dolly.repository.TransaksjonMappingRepository;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuples;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.lang.Math.ceilDiv;
import static java.util.Collections.emptyList;
import static org.apache.commons.lang3.BooleanUtils.isTrue;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Service
@RequiredArgsConstructor
public class TestgruppeService {

    private static final String GRUPPE_MELDING = "Gruppe med id %s ble ikke funnet.";

    private final MapperFacade mapperFacade;
    private final TestgruppeRepository testgruppeRepository;
    private final TransaksjonMappingRepository transaksjonMappingRepository;
    private final BrukerService brukerService;
    private final IdentService identService;
    private final BestillingService bestillingService;
    private final PersonService personService;
    private final PdlDataConsumer pdlDataConsumer;
    private final BrukerServiceConsumer brukerServiceConsumer;
    private final BestillingRepository bestillingRepository;
    private final IdentRepository identRepository;
    private final BrukerRepository brukerRepository;
    private final BrukerFavoritterRepository brukerFavoritterRepository;

    public Mono<Testgruppe> opprettTestgruppe(RsOpprettEndreTestgruppe rsTestgruppe) {

        return brukerService.fetchOrCreateBruker()
                .map(bruker -> Testgruppe.builder()
                        .navn(rsTestgruppe.getNavn())
                        .hensikt(rsTestgruppe.getHensikt())
                        .datoEndret(LocalDate.now())
                        .opprettetAvId(bruker.getId())
                        .opprettetAv(bruker)
                        .sistEndretAvId(bruker.getId())
                        .sistEndretAv(bruker)
                        .build())
                .flatMap(testgruppeRepository::save);
    }

    @Transactional
    public Mono<RsTestgruppeMedBestillingId> fetchPaginertTestgruppeById(Long gruppeId, Integer pageNo, Integer pageSize,
                                                                         String sortColumn, String sortRetning) {
        return harTilgang(gruppeId)
                .flatMap(tilgang -> {
                    if (isTrue(tilgang)) {
                        return brukerService.fetchOrCreateBruker()
                                .flatMap(bruker ->
                                        this.fetchTestgruppeById(gruppeId)
                                                .flatMap(testgruppe -> Mono.zip(
                                                        Mono.just(testgruppe),
                                                        Mono.just(bruker),
                                                        identRepository.countByGruppeId(testgruppe.getId()),
                                                        bestillingRepository.countByGruppeId(testgruppe.getId()),
                                                        identRepository.countByGruppeIdAndIBruk(testgruppe.getId(), true),
                                                        brukerRepository.findAll()
                                                                .reduce(new HashMap<Long, Bruker>(), (map, bruker1) -> {
                                                                    map.put(bruker1.getId(), bruker1);
                                                                    return map;
                                                                }),
                                                        identService.getTestidenterFromGruppePaginert(gruppeId, pageNo,
                                                                pageSize, sortColumn, sortRetning)))
                                                .flatMap(tuple -> {
                                                    var context = MappingContextUtils.getMappingContext();
                                                    context.setProperty("bruker", tuple.getT2());
                                                    context.setProperty("antallIdenter", tuple.getT3());
                                                    context.setProperty("antallBestillinger", tuple.getT4());
                                                    context.setProperty("antallIBruk", tuple.getT5());
                                                    context.setProperty("alleBrukere", tuple.getT6());
                                                    return Mono.just(mapperFacade.map(tuple.getT1(), RsTestgruppe.class, context))
                                                            .zipWith(Mono.just(tuple.getT7()));
                                                })
                                                .map(tuple -> {
                                                    var context = MappingContextUtils.getMappingContext();
                                                    context.setProperty("identer", tuple.getT2());
                                                    return mapperFacade.map(tuple.getT1(), RsTestgruppeMedBestillingId.class, context);
                                                }));
                    } else {
                        return Mono.error(new NotFoundException(GRUPPE_MELDING.formatted(gruppeId)));
                    }
                });
    }

    private Mono<Boolean> harTilgang(Long gruppeId) {

        return brukerService.fetchOrCreateBruker()
                .filter(bruker -> BrukerType.BANKID == bruker.getBrukertype())
                .flatMap(bruker -> brukerServiceConsumer.getKollegaerIOrganisasjon(bruker.getBrukerId())
                        .map(BrukereDTO::getBrukere)
                        .map(TestgruppeService::getGyldigeBrukere)
                        .flatMap(brukere -> brukere.isEmpty()
                                ? Mono.just(false)
                                : testgruppeRepository.findByOpprettetAv_BrukerIdIn(brukere, Pageable.unpaged())
                                        .map(Testgruppe::getId)
                                        .any(gruppeId::equals)))
                .switchIfEmpty(Mono.just(true));
    }

    public Mono<Testgruppe> fetchTestgruppeById(Long gruppeId) {

        return testgruppeRepository.findById(gruppeId)
                .switchIfEmpty(Mono.error(new NotFoundException(GRUPPE_MELDING.formatted(gruppeId))));
    }

    public Mono<RsTestgruppePage> getAllTestgrupper(Integer pageNo, Integer pageSize) {

        return brukerService.fetchOrCreateBruker()
                .flatMap(bruker ->
                        (bruker.getBrukertype() == BrukerType.BANKID
                                ? brukerServiceConsumer.getKollegaerIOrganisasjon(bruker.getBrukerId())
                                .map(BrukereDTO::getBrukere)
                                .map(TestgruppeService::getGyldigeBrukere)
                                .flatMap(brukere -> {
                                    if (brukere.isEmpty()) {
                                        return Mono.just(Tuples.of(List.<Testgruppe>of(), 0L));
                                    } else {
                                        return testgruppeRepository.findByOpprettetAv_BrukerIdIn(brukere,
                                                        PageRequest.of(pageNo, pageSize, Sort.by("id").descending()))
                                                .collectList()
                                                .zipWith(testgruppeRepository.countByOpprettetAv_BrukerIdIn(brukere));
                                    }
                                })
                                :
                                testgruppeRepository.findByOrderByIdDesc(PageRequest.of(pageNo, pageSize, Sort.by("id").descending()))
                                        .collectList()
                                        .zipWith(testgruppeRepository.countBy()))
                                .flatMap(tuple ->
                                        getRsTestgruppePage(pageNo, pageSize, bruker, tuple.getT1(), tuple.getT2())));
    }

    public Flux<Testgruppe> saveGrupper(Collection<Testgruppe> testgrupper) {

        return Flux.fromIterable(testgrupper)
                .flatMap(testgruppeRepository::save);
    }

    @Transactional
    public Mono<Void> deleteGruppeById(Long gruppeId) {

        return fetchTestgruppeById(gruppeId)
                .then(transaksjonMappingRepository.deleteByGruppeId(gruppeId))
                .then(bestillingService.slettBestillingerByGruppeId(gruppeId))
                .then(identRepository.findByGruppeId(gruppeId, Pageable.unpaged())
                        .collectList()
                        .map(testidenter -> mapperFacade.mapAsList(testidenter, TestidentDTO.class))
                        .flatMap(personService::recyclePersoner))
                .then(identRepository.deleteByGruppeId(gruppeId))
                .then(brukerRepository.deleteBrukerFavoritterByGroupId(gruppeId))
                .then(testgruppeRepository.deleteById(gruppeId));
    }

    public Mono<Testgruppe> oppdaterTestgruppe(Long gruppeId, RsOpprettEndreTestgruppe endreGruppe) {

        return fetchTestgruppeById(gruppeId)
                .zipWith(brukerService.fetchOrCreateBruker())
                .map(tuple -> {
                    tuple.getT1().setHensikt(endreGruppe.getHensikt());
                    tuple.getT1().setNavn(endreGruppe.getNavn());
                    tuple.getT1().setSistEndretAvId(tuple.getT2().getId());
                    tuple.getT1().setSistEndretAv(tuple.getT2());
                    tuple.getT1().setDatoEndret(LocalDate.now());
                    return tuple.getT1();
                })
                .flatMap(testgruppe -> brukerRepository.findById(testgruppe.getOpprettetAvId())
                        .zipWith(Mono.just(testgruppe)))
                .map(tuple -> {
                    tuple.getT2().setOpprettetAv(tuple.getT1());
                    return tuple.getT2();
                })
                .flatMap(testgruppeRepository::save);
    }

    public Mono<RsTestgruppePage> getTestgruppeByBrukerId(Integer pageNo, Integer pageSize, String brukerId) {

        return brukerService.fetchOrCreateBruker(brukerId)
                .flatMap(bruker -> {
                    if (isNotBlank(brukerId)) {

                        return Mono.zip(Mono.just(bruker),
                                testgruppeRepository.findByOpprettetAvIdOrderByIdDesc(bruker.getId(), PageRequest.of(pageNo, pageSize))
                                        .collectList(),
                                testgruppeRepository.countByOpprettetAvId(bruker.getId()));

                    } else if (bruker.getBrukertype() == BrukerType.AZURE ||
                               bruker.getBrukertype() == BrukerType.TEAM) {

                        return Mono.zip(Mono.just(bruker),
                                testgruppeRepository.findByOrderByIdDesc(PageRequest.of(pageNo, pageSize, Sort.by("id").descending()))
                                        .collectList(),
                                testgruppeRepository.countBy());

                    } else {

                        return brukerServiceConsumer.getKollegaerIOrganisasjon(bruker.getBrukerId())
                                .map(BrukereDTO::getBrukere)
                                .map(TestgruppeService::getGyldigeBrukere)
                                .flatMap(brukere -> brukere.isEmpty()
                                        ? Mono.zip(Mono.just(bruker), Mono.just(List.<Testgruppe>of()), Mono.just(0L))
                                        : Mono.zip(Mono.just(bruker),
                                                testgruppeRepository.findByOpprettetAv_BrukerIdIn(brukere,
                                                                PageRequest.of(pageNo, pageSize, Sort.by("id").descending()))
                                                        .collectList(),
                                                testgruppeRepository.countByOpprettetAv_BrukerIdIn(brukere)));
                    }
                })
                .flatMap(tuple ->
                        getRsTestgruppePage(pageNo, pageSize, tuple.getT1(), tuple.getT2(), tuple.getT3()));
    }

    private static List<String> getGyldigeBrukere(List<String> brukere) {

        return brukere.stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
    }

    private Mono<RsTestgruppePage> getRsTestgruppePage(Integer pageNo, Integer pageSize, Bruker bruker, List<Testgruppe> testgrupper, Long antall) {

        return brukerRepository.findAll()
                .reduce(new HashMap<Long, Bruker>(), (map, bruker1) -> {
                    map.put(bruker1.getId(), bruker1);
                    return map;
                })
                .flatMap(alleBrukere -> Mono.zip(
                        Flux.fromIterable(testgrupper)
                                .flatMap(testgruppe -> getRsTestgruppe(bruker, testgruppe, alleBrukere))
                                .collectList(),
                        brukerFavoritterRepository.findByBrukerId(bruker.getId())
                                .map(BrukerFavoritter::getGruppeId)
                                .collectList()
                                .flatMapMany(testgruppeRepository::findByIdIn)
                                .flatMap(testgruppe -> getRsTestgruppe(bruker, testgruppe, alleBrukere))
                                .collectList()))
                .map(grupper -> RsTestgruppePage.builder()
                        .pageNo(pageNo)
                        .antallPages(ceilDiv(antall.intValue(), pageSize))
                        .pageSize(pageSize)
                        .antallElementer(antall)
                        .contents(grupper.getT1())
                        .favoritter(grupper.getT2())
                        .build());
    }

    private Mono<RsTestgruppe> getRsTestgruppe(Bruker bruker, Testgruppe testgruppe, Map<Long, Bruker> alleBrukere) {

        return Mono.zip(
                        Mono.just(testgruppe),
                        identRepository.countByGruppeId(testgruppe.getId()),
                        bestillingRepository.countByGruppeId(testgruppe.getId()),
                        identRepository.countByGruppeIdAndIBruk(testgruppe.getId(), true))
                .map(data -> {
                    var context = MappingContextUtils.getMappingContext();
                    context.setProperty("bruker", bruker);
                    context.setProperty("antallIdenter", data.getT2());
                    context.setProperty("antallBestillinger", data.getT3());
                    context.setProperty("antallIBruk", data.getT4());
                    context.setProperty("alleBrukere", alleBrukere);
                    return mapperFacade.map(data.getT1(), RsTestgruppe.class, context);
                });
    }

    public Mono<Testgruppe> oppdaterTestgruppeMedLaas(Long gruppeId, RsLockTestgruppe lockTestgruppe) {

        return testgruppeRepository.findById(gruppeId)
                .switchIfEmpty(Mono.error(new NotFoundException("Finner ikke testgruppe med id = " + gruppeId)))
                .zipWith(brukerService.fetchOrCreateBruker())
                .map(tuple -> {
                    tuple.getT1().setSistEndretAvId(tuple.getT2().getId());
                    tuple.getT1().setSistEndretAv(tuple.getT2());
                    tuple.getT1().setDatoEndret(LocalDate.now());
                    tuple.getT1().setErLaast(isTrue(lockTestgruppe.getErLaast()));
                    tuple.getT1().setLaastBeskrivelse(isTrue(lockTestgruppe.getErLaast()) ?
                            lockTestgruppe.getLaastBeskrivelse() : null);
                    return tuple.getT1();
                })
                .flatMap(testgruppeRepository::save);
    }

    public Mono<String> leggTilIdent(Long gruppeId, String ident, Identmaster master) {

        return fetchTestgruppeById(gruppeId)
                .flatMap(testgruppe -> identService.saveIdentTilGruppe(ident, testgruppe.getId(), master, null))
                .flatMap(_ -> pdlDataConsumer.putStandalone(ident, true));
    }

    public Mono<Page<Testident>> getIdenter(Long gruppeId, Integer pageNo, Integer pageSize, String sortColumn, String sortRetning) {

        return identService.getTestidenterFromGruppePaginert(gruppeId, pageNo, pageSize, sortColumn, sortRetning);
    }

    public Flux<Testident> getIdenterLightweight(Long gruppeId) {

        return identRepository.findByGruppeId(gruppeId, Pageable.unpaged());
    }

    public Mono<Void> endreGruppeTilknytning(Long gruppeId, String brukerId) {

        return Mono.zip(fetchTestgruppeById(gruppeId),
                        brukerService.fetchBruker(brukerId))
                .flatMap(tuple -> {

                    if (tuple.getT1().getOpprettetAvId().equals(tuple.getT2().getId())) {
                        return Mono.error(new DollyFunctionalException(
                                "Gruppe med id %d er allerede tilknyttet bruker %s.".formatted(gruppeId, tuple.getT2().getBrukernavn())));
                    } else {
                        tuple.getT1().setOpprettetAvId(tuple.getT2().getId());
                        tuple.getT1().setSistEndretAvId(tuple.getT2().getId());
                        return testgruppeRepository.save(tuple.getT1());
                    }
                })
                .then();
    }

    public Flux<GruppeFragment> fetchGruppeByFragment(String gruppeFragment, String bankIdOrgNr) {

        var searchQueries = gruppeFragment.split(" ");
        var gruppeId = Arrays.stream(searchQueries)
                .filter(word -> word.matches("\\d+"))
                .findFirst()
                .orElse("");
        var gruppeNavn = Arrays.stream(searchQueries)
                .filter(word -> !word.matches("\\d+"))
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(" "));

        Mono<List<String>> optionalBankIdBrukere = isBlank(bankIdOrgNr) ?
                Mono.just(emptyList()) :
                brukerServiceConsumer.getBrukereIOrganisasjon(bankIdOrgNr)
                        .map(BrukereDTO::getBrukere);

        return optionalBankIdBrukere
                .flatMapMany(brukere ->
                        testgruppeRepository.findByIdAndNavnAndBrukere(gruppeId, gruppeNavn, brukere.toArray(new String[0])));
    }
}
