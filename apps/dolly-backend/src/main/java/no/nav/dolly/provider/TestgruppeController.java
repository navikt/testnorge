package no.nav.dolly.provider;

import io.swagger.v3.oas.annotations.Operation;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.service.GjenopprettGruppeService;
import no.nav.dolly.bestilling.service.ImportAvPersonerFraPdlService;
import no.nav.dolly.bestilling.service.LeggTilPaaGruppeService;
import no.nav.dolly.bestilling.service.OpprettPersonerByKriterierService;
import no.nav.dolly.bestilling.service.OpprettPersonerFraIdenterMedKriterierService;
import no.nav.dolly.domain.jpa.Testgruppe;
import no.nav.dolly.domain.projection.GruppeFragment;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingLeggTilPaaGruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.dolly.domain.resultset.entity.testgruppe.RsIdentMaster;
import no.nav.dolly.domain.resultset.entity.testgruppe.RsLockTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsOpprettEndreTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppe;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppeMedBestillingId;
import no.nav.testnav.libs.dto.dollybackend.v1.gruppe.RsTestgruppePage;
import no.nav.dolly.mapper.MappingContextUtils;
import no.nav.dolly.service.BestillingService;
import no.nav.dolly.service.SplittGruppeService;
import no.nav.dolly.service.TestgruppeService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.Set;

import static no.nav.dolly.config.CachingConfig.CACHE_BESTILLING;
import static no.nav.dolly.config.CachingConfig.CACHE_GRUPPE;

@Slf4j
@RestController
@RequestMapping(value = "api/v1/gruppe")
public class TestgruppeController extends AbstractJwtClaimsExtractor {

    private final BestillingService bestillingService;
    private final MapperFacade mapperFacade;
    private final ImportAvPersonerFraPdlService importAvPersonerFraPdlService;
    private final LeggTilPaaGruppeService leggTilPaaGruppeService;
    private final TestgruppeService testgruppeService;
    private final OpprettPersonerByKriterierService opprettPersonerByKriterierService;
    private final OpprettPersonerFraIdenterMedKriterierService opprettPersonerFraIdenterMedKriterierService;
    private final GjenopprettGruppeService gjenopprettGruppeService;
    private final SplittGruppeService splittGruppeService;

    public TestgruppeController(JsonMapper jsonMapper, BestillingService bestillingService,
                                MapperFacade mapperFacade, ImportAvPersonerFraPdlService importAvPersonerFraPdlService,
                                LeggTilPaaGruppeService leggTilPaaGruppeService, TestgruppeService testgruppeService,
                                OpprettPersonerByKriterierService opprettPersonerByKriterierService,
                                OpprettPersonerFraIdenterMedKriterierService opprettPersonerFraIdenterMedKriterierService,
                                GjenopprettGruppeService gjenopprettGruppeService, SplittGruppeService splittGruppeService) {

        super(jsonMapper);
        this.bestillingService = bestillingService;
        this.mapperFacade = mapperFacade;
        this.importAvPersonerFraPdlService = importAvPersonerFraPdlService;
        this.leggTilPaaGruppeService = leggTilPaaGruppeService;
        this.testgruppeService = testgruppeService;
        this.opprettPersonerByKriterierService = opprettPersonerByKriterierService;
        this.opprettPersonerFraIdenterMedKriterierService = opprettPersonerFraIdenterMedKriterierService;
        this.gjenopprettGruppeService = gjenopprettGruppeService;
        this.splittGruppeService = splittGruppeService;
    }

    @CacheEvict(value = CACHE_GRUPPE, allEntries = true)
    @Transactional
    @PutMapping(value = "/{gruppeId}")
    @Operation(description = "Oppdater testgruppe")
    public Mono<RsTestgruppe> oppdaterTestgruppe(@PathVariable("gruppeId") Long gruppeId,
                                                 @RequestBody RsOpprettEndreTestgruppe testgruppe) {

        return testgruppeService.oppdaterTestgruppe(gruppeId, testgruppe)
                .map(testgruppe1 -> {
                    var context = MappingContextUtils.getMappingContext();
                    context.setProperty("bruker", testgruppe1.getSistEndretAv());
                    return mapperFacade.map(testgruppe1, RsTestgruppe.class, context);
                });
    }

    @CacheEvict(value = CACHE_GRUPPE, allEntries = true)
    @Transactional
    @PutMapping(value = "/{gruppeId}/ident/{ident}")
    @Operation(description = "Legg til ident paa gruppe")
    public Mono<String> leggTilIdent(@PathVariable("gruppeId") Long gruppeId,
                                     @PathVariable("ident") String ident,
                                     @RequestParam no.nav.testnav.libs.dto.dollybackend.v1.systemtype.Identmaster master) {

        return testgruppeService.leggTilIdent(gruppeId, ident, master);
    }

    @CacheEvict(value = CACHE_GRUPPE, allEntries = true)
    @Transactional
    @PutMapping(value = "/{gruppeId}/tilknytning/{brukerId}")
    @Operation(description = "Endre tilknytning av gruppe")
    public Mono<Void> endreGruppeTilknytning(@PathVariable("gruppeId") Long gruppeId,
                                             @PathVariable("brukerId") String brukerId) {

        return testgruppeService.endreGruppeTilknytning(gruppeId, brukerId);
    }

    @CacheEvict(value = CACHE_GRUPPE, allEntries = true)
    @Transactional
    @PutMapping(value = "/{gruppeId}/laas")
    @Operation(description = "Oppdater testgruppe Laas")
    public Mono<Testgruppe> oppdaterTestgruppeLaas(@PathVariable("gruppeId") Long gruppeId,
                                                   @RequestBody RsLockTestgruppe lockTestgruppe) {

        return testgruppeService.oppdaterTestgruppeMedLaas(gruppeId, lockTestgruppe);
    }

    @CacheEvict(value = {CACHE_GRUPPE, CACHE_BESTILLING}, allEntries = true)
    @PostMapping
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(description = "Opprett testgruppe")
    public Mono<RsTestgruppe> opprettTestgruppe(@RequestBody RsOpprettEndreTestgruppe createTestgruppeRequest) {

        return testgruppeService.opprettTestgruppe(createTestgruppeRequest)
                .map(testgruppe -> {
                    var context = MappingContextUtils.getMappingContext();
                    context.setProperty("bruker", testgruppe.getOpprettetAv());
                    return mapperFacade.map(testgruppe, RsTestgruppe.class, context);
                });
    }

    @GetMapping("/{gruppeId}/page/{pageNo}")
    @Operation(description = "Hent paginert testgruppe")
    public Mono<RsTestgruppeMedBestillingId> getPaginertTestgruppe(@PathVariable("gruppeId") Long gruppeId,
                                                                   @PathVariable("pageNo") Integer pageNo,
                                                                   @RequestParam Integer pageSize,
                                                                   @RequestParam(required = false) String sortKolonne,
                                                                   @RequestParam(required = false) String sortRetning) {

        return testgruppeService.fetchPaginertTestgruppeById(gruppeId, pageNo, pageSize, sortKolonne, sortRetning);
    }

    @Cacheable(CACHE_GRUPPE)
    @GetMapping("/{gruppeId}")
    @Operation(description = "Hent testgruppe")
    public Mono<RsTestgruppeMedBestillingId> getTestgruppe(@PathVariable("gruppeId") Long gruppeId) {

        return testgruppeService.fetchPaginertTestgruppeById(gruppeId, 0, 2000, null, null);
    }

    @GetMapping("/{gruppeId}/identer")
    @Operation(description = "Hent kun ident og master for alle identer i en gruppe")
    public Flux<RsIdentMaster> getGruppeIdenter(@PathVariable("gruppeId") Long gruppeId) {

        return testgruppeService.getIdenterLightweight(gruppeId)
                .map(ident -> new RsIdentMaster(ident.getIdent(), ident.getMaster()));
    }

    @Cacheable(CACHE_GRUPPE)
    @GetMapping
    @Operation(description = "Hent testgrupper")
    @Transactional
    public Mono<RsTestgruppePage> getTestgrupper(
            @RequestParam(value = "pageNo", required = false, defaultValue = "0") Integer pageNo,
            @RequestParam(value = "pageSize", required = false, defaultValue = "10000") Integer pageSize,
            @RequestParam(name = "brukerId", required = false) String brukerId) {

        return testgruppeService.getTestgruppeByBrukerId(pageNo, pageSize, brukerId);
    }

    @Cacheable(CACHE_GRUPPE)
    @GetMapping("/page/{pageNo}")
    @Operation(description = "Hent paginerte testgrupper")
    public Mono<RsTestgruppePage> getTestgrupper(@PathVariable(value = "pageNo") Integer pageNo,
                                                 @RequestParam(value = "pageSize") Integer pageSize) {

        return testgruppeService.getAllTestgrupper(pageNo, pageSize);

    }

    @GetMapping("/soekGruppe")
    @Operation(description = "Hent grupper basert på fragment")
    public Flux<GruppeFragment> getGrupperByFragment(@RequestHeader Map<String, String> headers,
                                                     @RequestParam(value = "fragment") String fragment) {

        var bankIdOrgNr = getBankIdOrgNr(headers);
        return testgruppeService.fetchGruppeByFragment(fragment, bankIdOrgNr);
    }

    @CacheEvict(value = CACHE_GRUPPE, allEntries = true)
    @DeleteMapping("/{gruppeId}")
    @Operation(description = "Slett gruppe")
    public Mono<Void> slettgruppe(@PathVariable("gruppeId") Long gruppeId) {

        return testgruppeService.deleteGruppeById(gruppeId);
    }

    @CacheEvict(value = {CACHE_BESTILLING, CACHE_GRUPPE}, allEntries = true)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/{gruppeId}/bestilling")
    @Operation(description = "Opprett berikede testpersoner basert på fødselsdato, kjønn og identtype")
    public Mono<RsBestillingStatus> opprettIdentBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                           @RequestBody RsDollyBestillingRequest request) {

        return bestillingService.saveBestilling(gruppeId, request,
                        request.getAntall(), null, request.getNavSyntetiskIdent(), request.getBeskrivelse())
                .map(bestilling -> {
                    opprettPersonerByKriterierService.executeAsync(bestilling);
                    return mapperFacade.map(bestilling, RsBestillingStatus.class);
                });
    }

    @Operation(description = "Opprett berikede testpersoner basert på eskisterende identer")
    @CacheEvict(value = {CACHE_BESTILLING, CACHE_GRUPPE}, allEntries = true)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/{gruppeId}/bestilling/fraidenter")
    public Mono<RsBestillingStatus> opprettIdentBestillingFraIdenter(@PathVariable("gruppeId") Long gruppeId,
                                                                     @RequestBody RsDollyBestillingFraIdenterRequest request) {

        return bestillingService.saveBestilling(gruppeId, request,
                        request.getOpprettFraIdenter().size(), request.getOpprettFraIdenter(), null, null)
                .map(bestilling -> {
                    opprettPersonerFraIdenterMedKriterierService.executeAsync(bestilling);
                    return mapperFacade.map(bestilling, RsBestillingStatus.class);
                });
    }

    @Operation(description = "Importere testpersoner fra PDL og legg til berikning non-PDL artifacter")
    @CacheEvict(value = {CACHE_BESTILLING, CACHE_GRUPPE}, allEntries = true)
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/{gruppeId}/bestilling/importfrapdl")
    public Mono<RsBestillingStatus> importAvIdenterFraPdlBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                                    @RequestBody RsDollyImportFraPdlRequest request) {

        return bestillingService.saveBestilling(gruppeId, request)
                .map(bestilling -> {
                    importAvPersonerFraPdlService.executeAsync(bestilling);
                    return mapperFacade.map(bestilling, RsBestillingStatus.class);
                });
    }

    @Operation(description = "Legg til berikning på alle i gruppe")
    @CacheEvict(value = {CACHE_BESTILLING, CACHE_GRUPPE}, allEntries = true)
    @ResponseStatus(HttpStatus.OK)
    @PutMapping("/{gruppeId}/leggtilpaagruppe")
    public Mono<RsBestillingStatus> endreGruppeLeggTil(@PathVariable("gruppeId") Long gruppeId,
                                                       @RequestBody RsDollyBestillingLeggTilPaaGruppe request) {

        return bestillingService.saveBestilling(gruppeId, request)
                .map(bestilling -> {
                    leggTilPaaGruppeService.executeAsync(bestilling);
                    return mapperFacade.map(bestilling, RsBestillingStatus.class);
                });
    }

    @CacheEvict(value = {CACHE_BESTILLING, CACHE_GRUPPE}, allEntries = true)
    @PutMapping("/{gruppeId}/gjenopprett")
    @Operation(description = "Gjenopprett testidenter tilhørende en gruppe med liste for tilhørende miljoer")
    public Mono<RsBestillingStatus> gjenopprettBestilling(@PathVariable("gruppeId") Long gruppeId,
                                                          @RequestParam(value = "miljoer", required = false) String miljoer) {

        return bestillingService.createBestillingForGjenopprettFraGruppe(gruppeId, miljoer)
                .map(bestilling -> {
                    gjenopprettGruppeService.executeAsync(bestilling);
                    return mapperFacade.map(bestilling, RsBestillingStatus.class);
                });
    }

    @CacheEvict(value = {CACHE_GRUPPE, CACHE_BESTILLING}, allEntries = true)
    @Transactional
    @PutMapping(value = "/{gruppeId}/identer/{identer}")
    @Operation(description = "Flytt angitte identer til denne gruppe")
    public Mono<Void> splittGruppe(@PathVariable("gruppeId") Long gruppeId,
                                   @PathVariable("identer") Set<String> identer) {

        return splittGruppeService.flyttIdenterTilDenneGruppe(gruppeId, identer);
    }
}
