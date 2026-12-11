package no.nav.organisasjonforvalter.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.organisasjonforvalter.consumer.MiljoerServiceConsumer;
import no.nav.organisasjonforvalter.consumer.OrganisasjonOrgnummerServiceConsumer;
import no.nav.organisasjonforvalter.consumer.OrganisasjonServiceConsumer;
import no.nav.testnav.libs.dto.organisasjon.v1.OrganisasjonDTO;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@Service
@RequiredArgsConstructor
public class LedigOrgnummerService {

    private static final int MAKS_FORSOEK = 5;
    private static final String VALGFRITT_OPPSLAGSMILJOE = "q4";

    private final OrganisasjonOrgnummerServiceConsumer organisasjonOrgnummerServiceConsumer;
    private final MiljoerServiceConsumer miljoerServiceConsumer;
    private final OrganisasjonServiceConsumer organisasjonServiceConsumer;

    public String hentLedigOrgnummer() {

        var miljoer = miljoerServiceConsumer.getOrgMiljoer().block();

        for (var forsoek = 1; forsoek <= MAKS_FORSOEK; forsoek++) {
            var orgnummer = organisasjonOrgnummerServiceConsumer.getOrgnummer();
            if (isBlank(orgnummer)) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Fikk ikke orgnummer fra testnav-orgnummer-service");
            }
            if (isLedig(orgnummer, miljoer)) {
                return orgnummer;
            }
        }

        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Fant ikke ledig orgnummer etter %d forsøk, alle fantes allerede i ereg".formatted(MAKS_FORSOEK));
    }

    private boolean isLedig(String orgnummer, Set<String> miljoer) {

        if (isNull(miljoer) || miljoer.isEmpty()) {
            return true;
        }

        List<Map<String, OrganisasjonDTO>> oppslag = organisasjonServiceConsumer.getStatus(Set.of(orgnummer), miljoer)
                .collectList()
                .block();

        if (isNull(oppslag)) {
            return true;
        }

        var miljoerMedOrgnummer = oppslag.stream()
                .flatMap(iMiljoe -> iMiljoe.entrySet().stream())
                .filter(iMiljoe -> {
                    var organisasjon = iMiljoe.getValue();
                    if (nonNull(organisasjon) && isNotBlank(organisasjon.getError())) {
                        var miljoe = iMiljoe.getKey();
                        if (VALGFRITT_OPPSLAGSMILJOE.equals(miljoe)) {
                            log.warn("Klarte ikke å sjekke om organisasjonsnummeret er ledig i {}. Bestillingen kan fortsette uten bekreftelse fra dette miljøet.",
                                    VALGFRITT_OPPSLAGSMILJOE);
                        } else {
                            log.warn("Klarte ikke å sjekke om organisasjonsnummeret er ledig i miljø {}.", miljoe);
                            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                                    "Kan ikke bekrefte at orgnummer %s er ledig i miljø %s".formatted(orgnummer, miljoe));
                        }
                    }
                    return nonNull(organisasjon) && isNotBlank(organisasjon.getOrgnummer());
                })
                .map(Map.Entry::getKey)
                .sorted()
                .toList();

        if (miljoerMedOrgnummer.isEmpty()) {
            return true;
        }

        log.info("Orgnummer {} finnes allerede i miljø {}, henter nytt orgnummer.", orgnummer, miljoerMedOrgnummer);
        return false;
    }
}
