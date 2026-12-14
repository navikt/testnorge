package no.nav.dolly.service;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.consumer.brukerservice.BrukerServiceConsumer;
import no.nav.dolly.consumer.brukerservice.dto.BrukereDTO;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.dolly.domain.jpa.BrukerFavoritter;
import no.nav.dolly.domain.jpa.Team;
import no.nav.dolly.domain.jpa.Testgruppe;
import no.nav.dolly.exceptions.NotFoundException;
import no.nav.dolly.libs.security.config.ReactiveRequestContext;
import no.nav.dolly.repository.BrukerFavoritterRepository;
import no.nav.dolly.repository.BrukerRepository;
import no.nav.dolly.repository.TeamBrukerRepository;
import no.nav.dolly.repository.TeamRepository;
import no.nav.dolly.repository.TestgruppeRepository;
import no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType;
import no.nav.testnav.libs.reactivesecurity.action.GetUserInfo;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static java.util.Objects.isNull;
import static no.nav.dolly.config.CachingConfig.CACHE_BRUKER;
import static no.nav.testnav.libs.reactivecore.web.WebClientHeader.USER_ID;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Service
@RequiredArgsConstructor
public class BrukerService {

    private final BrukerFavoritterRepository brukerFavoritterRepository;
    private final BrukerRepository brukerRepository;
    private final BrukerServiceConsumer brukerServiceConsumer;
    private final CurrentAuthenticationService currentAuthenticationService;
    private final GetUserInfo getUserInfo;
    private final TestgruppeRepository testgruppeRepository;
    private final TeamBrukerRepository teamBrukerRepository;
    private final TeamRepository teamRepository;

    public Mono<Bruker> fetchBruker(String brukerId) {

        return brukerRepository.findByBrukerId(brukerId)
                .switchIfEmpty(Mono.error(new NotFoundException("Bruker med brukerId %s ikke funnet".formatted(brukerId))));
    }

    public Mono<Bruker> fetchOrCreateBruker(String brukerId) {
        return getUserInfo.call()
                .flatMap(auth -> {
                    if (isNotBlank(auth.brukernavn())) {
                        return brukerRepository.findByBrukerId(isNotBlank(brukerId) ? brukerId : auth.id());
                    } else {
                        return ReactiveRequestContext.getContext()
                                .flatMap(context -> {
                                    var navIdent = context.getHeaders().getFirst(USER_ID);
                                    return isNotBlank(navIdent) ?
                                            brukerRepository.findByNavident(navIdent) :
                                            Mono.empty();
                                });
                    }
                })
                .switchIfEmpty(createBruker())
                .flatMap(bruker -> isNull(bruker.getRepresentererTeam()) ?
                        Mono.just(bruker) :
                        teamRepository.findById(bruker.getRepresentererTeam())
                                .flatMap(team -> brukerRepository.findById(team.getBrukerId())));
    }

    public Mono<Bruker> fetchOrCreateBruker() {

        return fetchOrCreateBruker(null);
    }

    @CacheEvict(value = {CACHE_BRUKER}, allEntries = true)
    public Mono<Bruker> createBruker() {

        return currentAuthenticationService.getAuthUser(getUserInfo)
                .flatMap(brukerRepository::save);
    }

    public Mono<Bruker> fetchBrukerWithoutTeam(String brukerId) {

        // Hensikten er å fremtvinge identifkasjon fra USER_ID-header når brukernavn ikke eksisterer i sikkerhetstoken
        return getUserInfo.call()
                .flatMap(auth ->
                        isNotBlank(auth.brukernavn()) ? Mono.just(auth) : Mono.empty())
                .flatMap(auth ->
                        brukerRepository.findByBrukerId(isBlank(brukerId) ? auth.id() : brukerId))
                .switchIfEmpty(ReactiveRequestContext.getContext()
                        .flatMap(context -> {
                            var navIdent = context.getHeaders().getFirst(USER_ID);
                            if (isNotBlank(navIdent)) {
                                return brukerRepository.findByNavident(navIdent)
                                        .switchIfEmpty(createBruker());
                            } else {
                                return createBruker();
                            }
                        }));
    }

    public Mono<Bruker> fetchBrukerWithoutTeam() {

        return fetchBrukerWithoutTeam(null);
    }

    public Flux<Team> fetchTeamsForCurrentBruker() {

        return fetchBrukerWithoutTeam()
                .flatMapMany(bruker ->
                        teamBrukerRepository.findAllByBrukerId(bruker.getId())
                                .flatMap(teamBruker -> teamRepository.findById(teamBruker.getTeamId())));
    }

    public Mono<Bruker> leggTilFavoritt(Long gruppeId) {

        return fetchTestgruppe(gruppeId)
                .flatMap(gruppe -> fetchOrCreateBruker()
                        .flatMap(bruker -> brukerFavoritterRepository.save(BrukerFavoritter.builder()
                                        .brukerId(bruker.getId())
                                        .gruppeId(gruppe.getId())
                                        .build())
                                .thenReturn(bruker)));
    }

    public Mono<Bruker> fjernFavoritt(Long gruppeId) {

        return fetchTestgruppe(gruppeId)
                .flatMap(gruppe ->
                        fetchOrCreateBruker()
                                .flatMap(bruker -> brukerFavoritterRepository.deleteByBrukerIdAndGruppeId(
                                                bruker.getId(),
                                                gruppe.getId())
                                        .thenReturn(bruker)));
    }

    public Flux<Bruker> fetchBrukere() {

        return fetchBrukerWithoutTeam()
                .flatMapMany(bruker -> BrukerType.AZURE == bruker.getBrukertype() ?
                        brukerRepository.findByOrderById() :
                        brukerServiceConsumer.getKollegaerIOrganisasjon(bruker.getBrukerId())
                                .map(BrukereDTO::getBrukere)
                                .flatMapMany(brukerRepository::findByBrukerIdInOrderByBrukernavn));
    }

    private Mono<Testgruppe> fetchTestgruppe(Long gruppeId) {

        return testgruppeRepository.findById(gruppeId)
                .switchIfEmpty(Mono.error(new NotFoundException("Finner ikke gruppe basert på gruppeID: " + gruppeId)));
    }

    public Mono<Bruker> setRepresentererTeam(Long teamId) {

        return fetchBrukerWithoutTeam()
                .flatMap(bruker -> {

                    if (isNull(teamId)) {
                        bruker.setRepresentererTeam(null);
                        return brukerRepository.save(bruker);

                    } else {
                        return teamRepository.findById(teamId)
                                .switchIfEmpty(Mono.error(new NotFoundException("Fant ikke team med ID: " + teamId)))
                                .flatMap(_ -> teamBrukerRepository.findByTeamIdAndBrukerId(teamId, bruker.getId())
                                        .switchIfEmpty(Mono.error(new IllegalArgumentException("Bruker er ikke medlem av teamet med ID: " + teamId))))
                                .flatMap(_ -> {
                                    bruker.setRepresentererTeam(teamId);
                                    return brukerRepository.save(bruker);
                                });
                    }
                });
    }

    public Mono<Bruker> findById(Long id) {

        return brukerRepository.findById(id);
    }
}
