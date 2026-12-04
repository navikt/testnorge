package no.nav.testnav.apps.templatesearchservice.service;

import lombok.RequiredArgsConstructor;
import no.nav.testnav.apps.templatesearchservice.domain.DollySoekRequest;
import no.nav.testnav.apps.templatesearchservice.domain.OpprettSoekMalRequest;
import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.domain.TenorRequest;
import no.nav.testnav.apps.templatesearchservice.domain.ValidertSoekMal;
import no.nav.testnav.libs.securitycore.validation.IdentValidCheck;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static java.util.Objects.isNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Service
@RequiredArgsConstructor
public class SoekMalValidationService {

    private static final int MAX_PAYLOAD_BYTES = 256 * 1024;
    private static final int IDENT_LENGTH = 11;

    private final JsonMapper jsonMapper;

    public ValidertSoekMal validate(SoekType soekType, OpprettSoekMalRequest request) {
        var malNavn = validateMalNavn(request.malNavn());
        var soekKriterier = validateSoekKriterier(soekType, request.soekKriterier());
        return new ValidertSoekMal(
                malNavn,
                soekKriterier);
    }

    public String validateMalNavn(String malNavn) {
        if (isBlank(malNavn)) {
            throw new ResponseStatusException(BAD_REQUEST, "Malnavn må oppgis.");
        }
        var trimmedMalNavn = malNavn.trim();
        if (trimmedMalNavn.length() > 100) {
            throw new ResponseStatusException(BAD_REQUEST, "Malnavn kan ikke være lengre enn 100 tegn.");
        }
        if (trimmedMalNavn.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(BAD_REQUEST, "Malnavn kan ikke inneholde kontrolltegn.");
        }
        validateNoPersonidentifikator(trimmedMalNavn);
        return trimmedMalNavn;
    }

    public void validateNoPersonidentifikator(String value) {
        if (containsPersonidentifikator(value)) {
            throw new ResponseStatusException(BAD_REQUEST, "Malen kan ikke inneholde fødselsnummer eller d-nummer.");
        }
    }

    private String validateSoekKriterier(SoekType soekType, JsonNode soekKriterier) {
        if (isNull(soekKriterier) || !soekKriterier.isObject()) {
            throw new ResponseStatusException(BAD_REQUEST, "Søkekriterier må være et JSON-objekt.");
        }

        try {
            var normalizedJson = jsonMapper.writeValueAsString(soekKriterier);
            if (normalizedJson.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
                throw new ResponseStatusException(BAD_REQUEST, "Søkekriteriene er for store.");
            }
            validateNoPersonidentifikator(soekKriterier);
            readSoekKriterier(soekType, soekKriterier);
            return normalizedJson;
        } catch (JacksonException exception) {
            throw new ResponseStatusException(BAD_REQUEST, "Søkekriteriene har ugyldig format.", exception);
        }
    }

    private void readSoekKriterier(SoekType soekType, JsonNode soekKriterier) {
        switch (soekType) {
            case TENOR -> jsonMapper.treeToValue(soekKriterier, TenorRequest.class);
            case DOLLY -> jsonMapper.readerFor(DollySoekRequest.class)
                    .without(EnumFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL)
                    .readValue(soekKriterier);
        }
    }

    private void validateNoPersonidentifikator(JsonNode node) {
        if (node.isString() || node.isNumber()) {
            validateNoPersonidentifikator(node.asString());
            return;
        }
        if (node.isObject()) {
            node.forEachEntry((fieldName, value) -> {
                validateNoPersonidentifikator(fieldName);
                validateNoPersonidentifikator(value);
            });
            return;
        }
        node.forEach(this::validateNoPersonidentifikator);
    }

    private static boolean containsPersonidentifikator(String value) {
        if (isNull(value) || value.length() < IDENT_LENGTH) {
            return false;
        }
        for (var index = 0; index <= value.length() - IDENT_LENGTH; index++) {
            var candidate = value.substring(index, index + IDENT_LENGTH);
            if (IdentValidCheck.isIdentValid(candidate)) {
                return true;
            }
        }
        return false;
    }
}
