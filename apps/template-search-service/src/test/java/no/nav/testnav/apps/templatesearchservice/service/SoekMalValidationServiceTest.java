package no.nav.testnav.apps.templatesearchservice.service;

import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import no.nav.testnav.apps.templatesearchservice.domain.OpprettSoekMalRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

class SoekMalValidationServiceTest {

    private JsonMapper jsonMapper;
    private SoekMalValidationService validationService;

    @BeforeEach
    void setUp() {
        jsonMapper = JsonMapper.builder().build();
        validationService = new SoekMalValidationService(jsonMapper);
    }

    @Test
    void shouldNormalizeValidPersonTemplate() {
        var request = new OpprettSoekMalRequest(
                "  Min Mal  ",
                jsonMapper.readTree("""
                        {"personstatus":"Bosatt"}
                        """));

        var result = validationService.validate(SoekType.TENOR, request);

        assertThat(result.malNavn()).isEqualTo("Min Mal");
        assertThat(result.soekKriterier()).isEqualTo("{\"personstatus\":\"Bosatt\"}");
    }

    @ParameterizedTest
    @EnumSource(SoekType.class)
    void shouldRejectPersonIdentifierAnywhereInTemplate(SoekType soekType) {
        var request = new OpprettSoekMalRequest(
                "Min mal",
                jsonMapper.readTree("""
                        {"avansert":{"fornavn":"verdi-41010100044-verdi"}}
                        """));

        assertThatThrownBy(() -> validationService.validate(soekType, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Malen kan ikke inneholde fødselsnummer eller d-nummer.");
    }

    @Test
    void shouldAcceptValidDollySoekTemplate() {
        var request = new OpprettSoekMalRequest(
                "Dolly-mal",
                jsonMapper.readTree("""
                        {"registreRequest":["SKJERMING"],"personRequest":{"kjoenn":"MANN","alderFom":18,"adresse":{"harBostedsadresse":true}}}
                        """));

        var result = validationService.validate(SoekType.DOLLY, request);

        assertThat(result.malNavn()).isEqualTo("Dolly-mal");
        assertThat(result.soekKriterier()).contains("\"alderFom\":18");
    }

    @Test
    void shouldRejectDollySoekTemplateWithInvalidFormat() {
        var request = new OpprettSoekMalRequest(
                "Dolly-mal",
                jsonMapper.readTree("""
                        {"personRequest":{"alderFom":"ikke-et-tall"}}
                        """));

        assertThatThrownBy(() -> validationService.validate(SoekType.DOLLY, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Søkekriteriene har ugyldig format.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"personRequest\":{\"kjoenn\":\"UGYLDIG\"}}",
            "{\"personRequest\":{\"adresse\":{\"addressebeskyttelse\":\"UGYLDIG\"}}}",
            "{\"registreRequest\":[\"UGYLDIG\"]}",
            "{\"kilde\":\"UGYLDIG\"}"
    })
    void shouldRejectDollySoekTemplateWithUnknownEnumValue(String soekKriterier) {
        var lenientEnumMapper = JsonMapper.builder()
                .configure(EnumFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true)
                .build();
        var lenientValidationService = new SoekMalValidationService(lenientEnumMapper);
        var request = new OpprettSoekMalRequest("Dolly-mal", lenientEnumMapper.readTree(soekKriterier));

        assertThatThrownBy(() -> lenientValidationService.validate(SoekType.DOLLY, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Søkekriteriene har ugyldig format.");
    }

    @Test
    void shouldRejectPersonIdentifierInObjectFieldName() {
        var request = new OpprettSoekMalRequest(
                "Min mal",
                jsonMapper.readTree("""
                        {"avansert":{"41010100044":"verdi"}}
                        """));

        assertThatThrownBy(() -> validationService.validate(SoekType.TENOR, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Malen kan ikke inneholde fødselsnummer eller d-nummer.");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Min mal, med komma!",
            "Én mal: A/B & C + 50 %? [2026_1]",
            "Ola's \"testmal\".",
            "Alder < 18 og inntekt > 0"
    })
    void shouldPreservePunctuationInTemplateName(String malNavn) {
        var request = new OpprettSoekMalRequest(
                "  " + malNavn + "  ",
                jsonMapper.readTree("{}"));

        var result = validationService.validate(SoekType.TENOR, request);

        assertThat(result.malNavn()).isEqualTo(malNavn);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9, 10, 13, 31, 127, 133, 159})
    void shouldRejectControlCharactersInTemplateName(int controlCharacter) {
        var malNavn = "Mal" + Character.toString(controlCharacter) + "navn";

        assertThatThrownBy(() -> validationService.validateMalNavn(malNavn))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Malnavn kan ikke inneholde kontrolltegn.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", " \t\n "})
    void shouldRejectBlankTemplateName(String malNavn) {
        assertThatThrownBy(() -> validationService.validateMalNavn(malNavn))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Malnavn må oppgis.");
    }

    @Test
    void shouldAllowTemplateNameOfOneHundredCharacters() {
        var malNavn = "A".repeat(99) + "!";

        assertThat(validationService.validateMalNavn(malNavn)).isEqualTo(malNavn);
    }

    @Test
    void shouldRejectTemplateNameLongerThanOneHundredCharacters() {
        var malNavn = "A".repeat(100) + "!";

        assertThatThrownBy(() -> validationService.validateMalNavn(malNavn))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Malnavn kan ikke være lengre enn 100 tegn.");
    }

    @Test
    void shouldRejectPersonIdentifierInTemplateNameWithPunctuation() {
        var request = new OpprettSoekMalRequest(
                "Min mal, 41010100044!",
                jsonMapper.readTree("{}"));

        assertThatThrownBy(() -> validationService.validate(SoekType.TENOR, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Malen kan ikke inneholde fødselsnummer eller d-nummer.");
    }

    @Test
    void shouldRejectNonObjectCriteria() {
        var request = new OpprettSoekMalRequest(
                "Min mal",
                jsonMapper.readTree("\"tekst\""));

        assertThatThrownBy(() -> validationService.validate(SoekType.TENOR, request))
                .isInstanceOf(ResponseStatusException.class)
                .hasFieldOrPropertyWithValue("statusCode", BAD_REQUEST)
                .hasFieldOrPropertyWithValue("reason", "Søkekriterier må være et JSON-objekt.");
    }
}
