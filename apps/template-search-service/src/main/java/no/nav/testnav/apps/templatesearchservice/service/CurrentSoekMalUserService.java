package no.nav.testnav.apps.templatesearchservice.service;

import lombok.RequiredArgsConstructor;
import no.nav.testnav.apps.templatesearchservice.consumers.DollyBackendConsumer;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalBrukerType;
import no.nav.testnav.apps.templatesearchservice.domain.SoekMalOwner;
import no.nav.testnav.libs.reactivesecurity.action.GetAuthenticatedToken;
import no.nav.testnav.libs.reactivesecurity.action.GetUserInfo;
import no.nav.testnav.libs.securitycore.domain.UserInfoExtended;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.regex.Pattern;

import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
@RequiredArgsConstructor
public class CurrentSoekMalUserService {

    private static final Pattern TEAM_BRUKER_ID_PATTERN = Pattern.compile("team-bruker-id-\\d+");

    private final GetAuthenticatedToken getAuthenticatedToken;
    private final GetUserInfo getUserInfo;
    private final DollyBackendConsumer dollyBackendConsumer;
    private final SoekMalValidationService validationService;

    public Mono<SoekMalOwner> getCurrentUser() {
        return getAuthenticatedUser()
                .flatMap(user -> {
                    if (user.brukertype() == SoekMalBrukerType.BANKID) {
                        return Mono.just(user);
                    }
                    return dollyBackendConsumer.getRepresentererTeamBrukerId()
                            .map(this::toTeamOwner)
                            .defaultIfEmpty(user);
                });
    }

    public Mono<SoekMalOwner> getAuthenticatedUser() {
        return getAuthenticatedToken.call()
                .filter(token -> !token.isClientCredentials())
                .flatMap(_ -> getUserInfo.call())
                .switchIfEmpty(Mono.error(new AccessDeniedException("Autentisert bruker mangler.")))
                .map(this::validateUserInfo)
                .map(this::toOwner);
    }

    private UserInfoExtended validateUserInfo(UserInfoExtended userInfo) {
        validateOwner(userInfo.id(), userInfo.brukernavn());
        return userInfo;
    }

    private SoekMalOwner toOwner(UserInfoExtended userInfo) {
        return new SoekMalOwner(
                userInfo.id(),
                userInfo.brukernavn(),
                toBrukerType(userInfo));
    }

    private SoekMalOwner toTeamOwner(String teamBrukerId) {

        var trimmedTeamBrukerId = teamBrukerId.trim();
        if (!TEAM_BRUKER_ID_PATTERN.matcher(trimmedTeamBrukerId).matches()) {
            throw new AccessDeniedException("Dolly returnerte ugyldig teamkontekst.");
        }
        validateOwner(trimmedTeamBrukerId, trimmedTeamBrukerId);
        return new SoekMalOwner(
                trimmedTeamBrukerId,
                trimmedTeamBrukerId,
                SoekMalBrukerType.TEAM);
    }

    private void validateOwner(String brukerId, String brukernavn) {

        if (isBlank(brukerId) ||
                isBlank(brukernavn) ||
                brukerId.length() > 100 ||
                brukernavn.length() > 100) {
            throw new AccessDeniedException("Autentisert bruker mangler påkrevde claims.");
        }
        validationService.validateNoPersonidentifikator(brukerId);
        validationService.validateNoPersonidentifikator(brukernavn);
    }

    private static SoekMalBrukerType toBrukerType(UserInfoExtended userInfo) {
        return userInfo.isBankId() ? SoekMalBrukerType.BANKID : SoekMalBrukerType.AZURE;
    }
}
