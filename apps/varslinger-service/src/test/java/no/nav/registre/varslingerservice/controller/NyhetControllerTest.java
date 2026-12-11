package no.nav.registre.varslingerservice.controller;

import no.nav.dolly.libs.nais.NaisEnvironmentApplicationContextInitializer;
import no.nav.registre.varslingerservice.repository.NyhetRepository;
import no.nav.registre.varslingerservice.repository.model.NyhetModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.security.oauth2.resourceserver.aad.issuer-uri=https://entra.example",
                "spring.security.oauth2.resourceserver.tokenx.issuer-uri=https://tokenx.example",
                "AZURE_APP_CLIENT_ID=entra-audience",
                "TOKEN_X_CLIENT_ID=tokenx-audience",
                "infostripe.admin-group=test-admin-group"
        })
@ContextConfiguration(initializers = NaisEnvironmentApplicationContextInitializer.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class NyhetControllerTest {

    private static final String URL = "/api/v1/nyhet";
    private static final String LATEST_URL = URL + "/siste";
    private static final String ENTRA = "https://entra.example";
    private static final String TOKENX = "https://tokenx.example";
    private static final String VALID_PAYLOAD = """
            {"title":"Opprinnelig tittel","beskrivelse":"Opprinnelig beskrivelse","message":"Opprinnelig melding"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NyhetRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        token("admin", ENTRA, "entra-audience", Map.of("NAVident", "Z999999", "groups", List.of("test-admin-group")));
        token("reader", ENTRA, "entra-audience", Map.of("NAVident", "Z999998", "groups", List.of("other")));
        token("tokenx", TOKENX, "tokenx-audience", Map.of("pid", "test-user", "groups", List.of("test-admin-group")));
        token("app", ENTRA, "entra-audience",
                Map.of("idtyp", "app", "NAVident", "Z999999", "groups", List.of("test-admin-group")));
        when(jwtDecoder.decode("invalid")).thenThrow(new BadJwtException("Invalid test token"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"reader", "tokenx"})
    void shouldAllowAuthenticatedUsersToReadAllAndLatestNews(String token) throws Exception {
        var news = saveNews("Nyhetstittel", "Nyhetsbeskrivelse", "Nyhetsmelding");

        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(news.getId()))
                .andExpect(jsonPath("$[0].title").value("Nyhetstittel"));
        mvc.perform(get(LATEST_URL).headers(headers -> headers.setBearerAuth(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(news.getId()))
                .andExpect(jsonPath("$.message").value("Nyhetsmelding"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"anonymous", "invalid", "app"})
    void shouldDenyUnauthenticatedAndAppOnlyTokensFromBothReadRoutes(String token) throws Exception {
        var expectedStatus = switch (token) {
            case "app" -> 403;
            default -> 401;
        };

        mvc.perform(getForToken(URL, token))
                .andExpect(status().is(expectedStatus));
        mvc.perform(getForToken(LATEST_URL, token))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void shouldReturnEmptyListAndNotFoundWhenThereIsNoNews() throws Exception {
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(LATEST_URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturnNewsWithTheHighestIdAsLatest() throws Exception {
        saveNews("Eldre", "Eldre beskrivelse", "Eldre melding");
        var latest = saveNews("Nyeste", "Nyeste beskrivelse", "Nyeste melding");

        mvc.perform(get(LATEST_URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(latest.getId()))
                .andExpect(jsonPath("$.title").value("Nyeste"));
    }

    @Test
    void shouldCreateReadUpdateAndDeleteNewsAsAdmin() throws Exception {
        var response = mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse();
        var id = objectMapper.readTree(response.getContentAsString()).path("id").asLong();

        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].message").value("Opprinnelig melding"));
        mvc.perform(put(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Oppdatert tittel","beskrivelse":"Oppdatert beskrivelse","message":"Oppdatert melding"}
                                """))
                .andExpect(status().isNoContent());
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Oppdatert tittel"))
                .andExpect(jsonPath("$[0].message").value("Oppdatert melding"));
        mvc.perform(delete(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin")))
                .andExpect(status().isNoContent());
        mvc.perform(put(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isNotFound());
        mvc.perform(delete(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin")))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"reader", "tokenx", "app"})
    void shouldForbidEveryWriteWithoutEntraAdminGroupAndKeepExistingNewsUnchanged(String token) throws Exception {
        var existing = saveNews("Eksisterende", "Beskrivelse beholdes", "Melding beholdes");

        mvc.perform(post(URL).headers(headers -> headers.setBearerAuth(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isForbidden());
        mvc.perform(put(URL + "/{id}", existing.getId()).headers(headers -> headers.setBearerAuth(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Endret","beskrivelse":"Endret","message":"Endret"}
                                """))
                .andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/{id}", existing.getId()).headers(headers -> headers.setBearerAuth(token)))
                .andExpect(status().isForbidden());

        assertThat(repository.count()).isEqualTo(1);
        assertUnchanged(existing.getId());
    }

    @ParameterizedTest
    @MethodSource("oversizedNews")
    void shouldRejectNewsWithFieldsLongerThanTheirMaximumForCreateAndUpdate(String payload) throws Exception {
        var existing = saveNews("Eksisterende", "Beskrivelse beholdes", "Melding beholdes");

        mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
        mvc.perform(put(URL + "/{id}", existing.getId()).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());

        assertThat(repository.count()).isEqualTo(1);
        assertUnchanged(existing.getId());
    }

    @ParameterizedTest
    @MethodSource("blankNews")
    void shouldRejectNewsWithBlankRequiredFields(String payload) throws Exception {
        mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
        assertThat(repository.count()).isZero();
    }

    @Test
    void shouldAcceptExactMaximumLengthsAndPreserveRawDescriptionWhitespace() throws Exception {
        var title = "t".repeat(100);
        var description = " " + "d".repeat(198) + " ";
        var message = "m".repeat(4000);

        var response = mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(title, description, message)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse();
        var created = objectMapper.readTree(response.getContentAsString());
        var id = created.path("id").asLong();

        assertThat(created.path("title").asText()).hasSize(100);
        assertThat(created.path("beskrivelse").asText()).isEqualTo(description);
        assertThat(created.path("message").asText()).hasSize(4000);
        assertThat(repository.findById(id).orElseThrow().getBeskrivelse()).isEqualTo(description);
    }

    @Test
    void shouldRejectMalformedNewsRequest() throws Exception {
        mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Uferdig","beskrivelse":"Beskrivelse","message":
                                """))
                .andExpect(status().isBadRequest());
        assertThat(repository.count()).isZero();
    }

    private void token(String name, String issuer, String audience, Map<String, Object> claims) {
        when(jwtDecoder.decode(name)).thenReturn(Jwt.withTokenValue(name).header("alg", "RS256")
                .issuer(issuer).audience(List.of(audience)).claims(values -> values.putAll(claims)).build());
    }

    private NyhetModel saveNews(String title, String description, String message) {
        return repository.save(NyhetModel.builder()
                .title(title)
                .beskrivelse(description)
                .message(message)
                .build());
    }

    private void assertUnchanged(long id) {
        var news = repository.findById(id).orElseThrow();
        assertThat(news.getTitle()).isEqualTo("Eksisterende");
        assertThat(news.getBeskrivelse()).isEqualTo("Beskrivelse beholdes");
        assertThat(news.getMessage()).isEqualTo("Melding beholdes");
    }

    private static MockHttpServletRequestBuilder getForToken(String url, String token) {
        var request = get(url);
        if (!"anonymous".equals(token)) {
            request.headers(headers -> headers.setBearerAuth(token));
        }
        return request;
    }

    private static String payload(String title, String description, String message) {
        return """
                {"title":"%s","beskrivelse":"%s","message":"%s"}
                """.formatted(title, description, message);
    }

    private static Stream<String> oversizedNews() {
        return Stream.of(
                payload("t".repeat(101), "Beskrivelse", "Melding"),
                payload("Tittel", " " + "d".repeat(199) + " ", "Melding"),
                payload("Tittel", "Beskrivelse", "m".repeat(4001))
        );
    }

    private static Stream<String> blankNews() {
        return Stream.of(
                payload(" ", "Beskrivelse", "Melding"),
                payload("Tittel", " ", "Melding"),
                payload("Tittel", "Beskrivelse", " ")
        );
    }
}
