package no.nav.dolly.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.consumer.nomapi.NomApiConsumer;
import no.nav.dolly.domain.jpa.Bruker;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.libs.security.config.ReactiveRequestContext;
import no.nav.dolly.repository.BrukerRepository;
import no.nav.testnav.libs.reactivesecurity.action.GetUserInfo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.Locale;

import static java.util.Objects.isNull;
import static no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType.AZURE;
import static no.nav.testnav.libs.dto.dollybackend.v1.bruker.BrukerType.BANKID;
import static no.nav.testnav.libs.reactivecore.web.WebClientHeader.USER_ID;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class CurrentAuthenticationService {

    private static final String UKJENT_BRUKER = """
            Fant ikke bruker med epost: %s. Hvis du allerede er Dollybruker ta
            kontakt med teamet slik at de kan oppdatere din gamle epost til ny epost.
            Hvis du ikke allerede er bruker, logg inn første gang fra frontend og
            så vil brukerdata automatisk bli registeret.
            """;

    private static final String UKJENT_NAVIDENT =
            "Ugyldig '%s' header angitt for identifikasjon av bruker.".formatted(USER_ID);


    private final NomApiConsumer nomApiConsumer;
    private final BrukerRepository brukerRepository;

    public Mono<Bruker> getAuthUser(GetUserInfo userInfo) {

        return userInfo.call()
                .flatMap(userInfoExtended -> {

                    if (isBlank(userInfoExtended.brukernavn())) {

                        return ReactiveRequestContext.getContext()
                                .flatMap(context -> {

                                    if (isBlank(context.getHeaders().getFirst(USER_ID))) {
                                        return Mono.error(new DollyFunctionalException(
                                                "Fant ikke brukerdata hverken i token eller i %s header".formatted(USER_ID)));
                                    } else {
                                        return Mono.just(context.getHeaders().getFirst(USER_ID));
                                    }
                                })
                                .map(userId -> userId.toUpperCase(Locale.ROOT))
                                .flatMap(userId -> nomApiConsumer.getNavIdent(userId)
                                        .switchIfEmpty(Mono.error(new DollyFunctionalException(UKJENT_NAVIDENT)))
                                        .flatMap(response -> {
                                            if (isNull(response.getData()) || isNull(response.getData().getRessurs()) ||
                                                !userId.equals(response.getData().getRessurs().getNavident())) {
                                                return Mono.error(new DollyFunctionalException(UKJENT_NAVIDENT));
                                            } else {
                                                return Mono.just(response.getData().getRessurs());
                                            }
                                        }))

                                .flatMap(nomRessurs -> brukerRepository.findByEpost(nomRessurs.getEpost())
                                        .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND,
                                                String.format(UKJENT_BRUKER, nomRessurs.getEpost()))))

                                        .doOnNext(bruker -> bruker.setNavident(nomRessurs.getNavident())));
                    } else {

                        return Mono.just(Bruker.builder()
                                .brukerId(userInfoExtended.id())
                                .brukernavn(userInfoExtended.brukernavn())
                                .navident(userInfoExtended.navIdent())
                                .epost(userInfoExtended.epost())
                                .brukertype(userInfoExtended.isBankId() ? BANKID : AZURE)
                                .build());
                    }
                });
    }
}