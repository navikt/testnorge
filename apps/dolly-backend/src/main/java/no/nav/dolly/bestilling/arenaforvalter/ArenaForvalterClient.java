package no.nav.dolly.bestilling.arenaforvalter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaAap115Service;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaAapService;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaBrukerService;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaDagpengerService;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaStansYtelseService;
import no.nav.dolly.bestilling.arenaforvalter.utils.ArenaEksisterendeVedtakUtil;
import no.nav.dolly.config.ApplicationConfig;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.resultset.dolly.DollyPerson;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.dolly.util.IdentTypeUtil;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.arena.Arenadata;
import no.nav.testnav.libs.reactivecore.web.WebClientError;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static java.util.Objects.nonNull;
import static no.nav.dolly.bestilling.arenaforvalter.utils.ArenaStatusUtil.AAP;
import static no.nav.dolly.bestilling.arenaforvalter.utils.ArenaStatusUtil.AAP115;
import static no.nav.dolly.bestilling.arenaforvalter.utils.ArenaStatusUtil.ANDREFEIL;
import static no.nav.dolly.bestilling.arenaforvalter.utils.ArenaStatusUtil.BRUKER;
import static no.nav.dolly.bestilling.arenaforvalter.utils.ArenaStatusUtil.DAGPENGER;
import static no.nav.dolly.bestilling.arenaforvalter.utils.ArenaStatusUtil.fmtResponse;
import static no.nav.dolly.errorhandling.ErrorStatusDecoder.getInfoVenter;
import static no.nav.dolly.util.EnvironmentValidationUtil.validateEnvironments;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArenaForvalterClient implements ValidationClientRegister {

    private static final String NOT_SUPPORTED = "Avvik: Arena har sluttet å støtte ikke-syntetiske identer.";
    private static final String MILJOE_FMT = "%s$BRUKER= %s";
    private static final String SYSTEM = "Arena";

    private final ApplicationConfig applicationConfig;
    private final ArenaAap115Service arenaAap115Service;
    private final ArenaAapService arenaAapService;
    private final ArenaBrukerService arenaBrukerService;
    private final ArenaDagpengerService arenaDagpengerService;
    private final ArenaForvalterConsumer arenaForvalterConsumer;
    private final ArenaStansYtelseService arenaStansYtelseService;
    private final TransactionHelperService transactionHelperService;

    @Override
    public Set<String> getBestillingsfelter() {
        return Set.of("arenaforvalter");
    }

    @Override
    public Mono<String> valider(RsDollyUtvidetBestilling bestilling) {

        return arenaForvalterConsumer.getEnvironments()
                .map(miljoer -> validateEnvironments(bestilling, nonNull(bestilling.getArenaforvalter()),
                        miljoer, "Arena-data"));
    }

    @Override
    public Mono<BestillingProgress> gjenopprett(RsDollyUtvidetBestilling bestilling, DollyPerson dollyPerson, BestillingProgress progress) {

        return Mono.just(bestilling)
                .filter(best -> nonNull(best.getArenaforvalter()))
                .map(RsDollyUtvidetBestilling::getArenaforvalter)
                .flatMap(ordre -> arenaForvalterConsumer.getEnvironments()
                        .map(miljoer -> miljoer.stream()
                                .filter(bestilling.getEnvironments()::contains)
                                .collect(Collectors.toSet()))
                        .flatMap(miljoer -> oppdaterStatus(progress, miljoer.stream()
                                .map(miljo -> String.format(MILJOE_FMT, miljo, getInfoVenter(SYSTEM)))
                                .collect(Collectors.joining(",")))
                                .thenReturn(miljoer))
                        .flatMap(miljoer -> doArenaOpprett(ordre, dollyPerson.getIdent(), miljoer)
                                .timeout(Duration.ofSeconds(applicationConfig.getClientTimeout()))
                                .onErrorResume(error -> Mono.just(fmtResponse(miljoer, ANDREFEIL, WebClientError.describe(error).getMessage())))
                                .flatMap(status -> oppdaterStatus(progress, status))));
    }

    private Mono<String> doArenaOpprett(Arenadata arenadata, String ident, Set<String> miljoer) {

        return Flux.fromIterable(miljoer)
                .flatMap(miljoe -> {

                    if (IdentTypeUtil.isSyntetisk(ident)) {

                        return arenaForvalterConsumer.getArenaBruker(ident, miljoe)
                                .map(arenaArbeidsokerStatus -> ArenaEksisterendeVedtakUtil.getArenaOperasjoner(arenadata, arenaArbeidsokerStatus))
                                .flatMapMany(arenaOperasjoner -> Flux.concat(

                                        arenaBrukerService.sendBruker(arenadata, arenaOperasjoner, ident, miljoe)
                                                .map(brukerStatus -> fmtResponse(miljoe, BRUKER, brukerStatus)),

                                        arenaAap115Service.sendAap115(arenadata, arenaOperasjoner, ident, miljoe)
                                                .map(aap115tstaus -> fmtResponse(miljoe, AAP115, aap115tstaus)),

                                        arenaStansYtelseService.stopYtelse(arenaOperasjoner, ident, miljoe),

                                        arenaAapService.sendAap(arenadata, arenaOperasjoner, ident, miljoe)
                                                .map(aapStataus -> fmtResponse(miljoe, AAP, aapStataus)),

                                        arenaDagpengerService.sendDagpenger(arenadata, arenaOperasjoner, ident, miljoe)
                                                .map(dagpengerStatus -> fmtResponse(miljoe, DAGPENGER, dagpengerStatus))
                                ));
                    } else {
                        return Flux.just(fmtResponse(miljoe, BRUKER, NOT_SUPPORTED));
                    }
                })
                .collect(Collectors.joining(","));
    }

    private Mono<BestillingProgress> oppdaterStatus(BestillingProgress progress, String status) {

        return
                transactionHelperService.persister(progress, BestillingProgress::getArenaforvalterStatus,
                        BestillingProgress::setArenaforvalterStatus, StringUtils.left(status, 4000));
    }

    @Override
    public void release(List<String> identer) {

        arenaForvalterConsumer.deleteIdenter(identer)
                .collectList()
                .subscribe(_ -> log.info("Sletting utført mot Arena-forvalteren"));
    }
}
