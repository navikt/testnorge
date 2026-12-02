package no.nav.testnav.apps.templatesearchservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.apps.templatesearchservice.consumers.DollyBackendConsumer;
import no.nav.testnav.apps.templatesearchservice.consumers.dto.DollyTeamDTO;
import no.nav.testnav.apps.templatesearchservice.domain.OpprettSoekMalRequest;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOwner;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMal;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalLagreResult;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOversiktResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalResponse;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.domain.ValidertSoekMal;
import no.nav.testnav.apps.templatesearchservice.exception.DollyBackendUnavailableException;
import no.nav.testnav.apps.templatesearchservice.exception.SoekMalConflictException;
import no.nav.testnav.apps.templatesearchservice.exception.SoekMalNotFoundException;
import no.nav.testnav.apps.templatesearchservice.exception.SoekMalValidationException;
import no.nav.testnav.apps.templatesearchservice.repository.SoekMalRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static java.lang.String.CASE_INSENSITIVE_ORDER;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class SoekMalService {

    private static final String ALLE = "ALLE";
    private static final String UKJENT_TEAM = "Ukjent team";
    private static final Comparator<SoekMal> MAL_COMPARATOR =
            Comparator.comparing(SoekMal::getMalNavn, CASE_INSENSITIVE_ORDER)
                    .thenComparing(SoekMal::getId);
    private static final Comparator<SoekMalBrukerResponse> BRUKER_COMPARATOR =
            Comparator.comparing(SoekMalBrukerResponse::brukernavn, CASE_INSENSITIVE_ORDER)
                    .thenComparing(SoekMalBrukerResponse::brukerId);

    private final CurrentSoekMalUserService currentUserService;
    private final SoekMalAccessService accessService;
    private final DollyBackendConsumer dollyBackendConsumer;
    private final SoekMalValidationService validationService;
    private final SoekMalRepository malRepository;
    private final JsonMapper jsonMapper;

    public Mono<SoekMalLagreResult> save(SoekType soekType, OpprettSoekMalRequest request) {
        return Mono.fromSupplier(() -> validationService.validate(soekType, request))
                .flatMap(validertMal -> currentUserService.getCurrentUser()
                        .flatMap(owner -> save(soekType, owner, validertMal)));
    }

    public Flux<SoekMalResponse> getMaler(SoekType soekType, String brukerId) {
        return currentUserService.getAuthenticatedUser()
                .flatMapMany(currentUser -> accessService.getAccessibleMaler(currentUser, soekType)
                        .filter(mal -> isRequestedOwner(currentUser, brukerId, mal))
                        .sort(MAL_COMPARATOR)
                        .map(this::toResponse));
    }

    public Mono<SoekMalOversiktResponse> getMalOversikt(SoekType soekType) {
        return currentUserService.getAuthenticatedUser()
                .flatMap(currentUser -> accessService.getAccessibleMaler(currentUser, soekType)
                        .sort(Comparator.comparing(SoekMal::getSistOppdatert).reversed())
                        .distinct(SoekMal::getBrukerId)
                        .collectList()
                        .flatMap(this::getBrukereMedMaler)
                        .map(brukere -> new SoekMalOversiktResponse(
                                withAllUsersOption(currentUser, brukere))));
    }

    public Mono<SoekMalResponse> updateMalNavn(SoekType soekType, Long id, String malNavn) {
        return Mono.fromSupplier(() -> validationService.validateMalNavn(malNavn))
                .flatMap(validertMalNavn -> currentUserService.getCurrentUser()
                        .flatMap(owner -> updateMalNavn(soekType, id, owner, validertMalNavn)));
    }

    public Mono<Void> delete(SoekType soekType, Long id) {
        return currentUserService.getCurrentUser()
                .flatMap(owner -> malRepository.deleteByIdAndBrukerIdAndSoekType(id, owner.brukerId(), soekType))
                .filter(deletedRows -> deletedRows > 0)
                .switchIfEmpty(Mono.error(new SoekMalNotFoundException("Malen ble ikke funnet.")))
                .then();
    }

    private Mono<List<SoekMalBrukerResponse>> getBrukereMedMaler(List<SoekMal> maler) {
        Mono<List<DollyTeamDTO>> teamOppslag = maler.stream()
                .anyMatch(mal -> mal.getBrukertype() == SoekMalBrukerType.TEAM)
                ? dollyBackendConsumer.getTeams()
                : Mono.just(List.of());

        return teamOppslag
                .onErrorResume(DollyBackendUnavailableException.class, _ -> {
                    log.warn("Kunne ikke hente teamnavn fra Dolly. Viser ukjent team.");
                    return Mono.just(List.of());
                })
                .map(teams -> {
                    var teamNavn = new HashMap<String, String>();
                    teams.forEach(team -> teamNavn.put(team.brukerId(), team.navn()));
                    return maler.stream()
                            .map(mal -> new SoekMalBrukerResponse(
                                    mal.getBrukerId(),
                                    getBrukernavn(mal, teamNavn)))
                            .sorted(BRUKER_COMPARATOR)
                            .toList();
                });
    }

    private String getBrukernavn(SoekMal mal, Map<String, String> teamNavn) {
        if (mal.getBrukertype() != SoekMalBrukerType.TEAM) {
            return mal.getBrukernavn();
        }
        var navn = teamNavn.get(mal.getBrukerId());
        if (isBlank(navn)) {
            log.warn("Teamnavn mangler i svaret fra Dolly. Viser ukjent team.");
            return UKJENT_TEAM;
        }
        try {
            validationService.validateNoPersonidentifikator(navn);
            return navn;
        } catch (SoekMalValidationException _) {
            log.warn("Teamnavn inneholder en personidentifikator. Viser ukjent team.");
            return UKJENT_TEAM;
        }
    }

    private Mono<SoekMalLagreResult> save(
            SoekType soekType,
            SoekMalOwner owner,
            ValidertSoekMal validertMal
    ) {
        return malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase(
                        owner.brukerId(),
                        soekType,
                        validertMal.malNavn())
                .flatMap(existingMal -> saveExistingMal(existingMal, owner, validertMal))
                .switchIfEmpty(Mono.defer(() -> saveNewMal(soekType, owner, validertMal)))
                .onErrorResume(DataIntegrityViolationException.class, exception ->
                        malRepository.findByBrukerIdAndSoekTypeAndMalNavnIgnoreCase(
                                        owner.brukerId(),
                                        soekType,
                                        validertMal.malNavn())
                                .switchIfEmpty(Mono.error(exception))
                                .flatMap(existingMal -> saveExistingMal(existingMal, owner, validertMal)));
    }

    private Mono<SoekMalLagreResult> saveExistingMal(
            SoekMal existingMal,
            SoekMalOwner owner,
            ValidertSoekMal validertMal
    ) {
        existingMal.setMalNavn(validertMal.malNavn());
        existingMal.setSoekKriterier(validertMal.soekKriterier());
        existingMal.setBrukernavn(owner.brukernavn());
        existingMal.setBrukertype(owner.brukertype());
        existingMal.setSistOppdatert(Instant.now());
        return malRepository.save(existingMal)
                .map(mal -> new SoekMalLagreResult(toResponse(mal), false));
    }

    private Mono<SoekMalLagreResult> saveNewMal(
            SoekType soekType,
            SoekMalOwner owner,
            ValidertSoekMal validertMal
    ) {
        var now = Instant.now();
        var mal = SoekMal.builder()
                .malNavn(validertMal.malNavn())
                .soekType(soekType)
                .soekKriterier(validertMal.soekKriterier())
                .brukerId(owner.brukerId())
                .brukernavn(owner.brukernavn())
                .brukertype(owner.brukertype())
                .opprettet(now)
                .sistOppdatert(now)
                .build();
        return malRepository.save(mal)
                .map(savedMal -> new SoekMalLagreResult(toResponse(savedMal), true));
    }

    private Mono<SoekMalResponse> updateMalNavn(
            SoekType soekType,
            Long id,
            SoekMalOwner owner,
            String malNavn
    ) {
        return malRepository.findByIdAndBrukerIdAndSoekType(id, owner.brukerId(), soekType)
                .switchIfEmpty(Mono.error(new SoekMalNotFoundException("Malen ble ikke funnet.")))
                .map(mal -> rename(mal, owner, malNavn))
                .flatMap(malRepository::save)
                .map(this::toResponse)
                .onErrorMap(
                        DataIntegrityViolationException.class,
                        _ -> new SoekMalConflictException("En mal med dette navnet finnes allerede."));
    }

    private static SoekMal rename(
            SoekMal mal,
            SoekMalOwner owner,
            String malNavn
    ) {
        mal.setMalNavn(malNavn);
        mal.setBrukernavn(owner.brukernavn());
        mal.setBrukertype(owner.brukertype());
        mal.setSistOppdatert(Instant.now());
        return mal;
    }

    private static boolean isRequestedOwner(
            SoekMalOwner currentUser,
            String brukerId,
            SoekMal mal
    ) {
        if (ALLE.equals(brukerId)) {
            return isAzureOrTeam(currentUser);
        }
        return mal.getBrukerId().equals(brukerId);
    }

    private static List<SoekMalBrukerResponse> withAllUsersOption(
            SoekMalOwner currentUser,
            List<SoekMalBrukerResponse> brukere
    ) {
        if (!isAzureOrTeam(currentUser)) {
            return brukere;
        }
        return Stream.concat(
                        Stream.of(new SoekMalBrukerResponse(ALLE, ALLE)),
                        brukere.stream())
                .toList();
    }

    private static boolean isAzureOrTeam(SoekMalOwner user) {
        return user.brukertype() == SoekMalBrukerType.AZURE ||
                user.brukertype() == SoekMalBrukerType.TEAM;
    }

    private SoekMalResponse toResponse(SoekMal mal) {
        try {
            return new SoekMalResponse(
                    mal.getId(),
                    mal.getMalNavn(),
                    jsonMapper.readTree(mal.getSoekKriterier()),
                    mal.getOpprettet(),
                    mal.getSistOppdatert());
        } catch (JacksonException exception) {
            throw new IllegalStateException("Kunne ikke lese lagrede søkekriterier.", exception);
        }
    }

}
