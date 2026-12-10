package no.nav.registre.varslingerservice.controller;

import no.nav.dolly.libs.nais.NaisEnvironmentApplicationContextInitializer;
import no.nav.registre.varslingerservice.repository.InfostripeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
class InfostripeControllerTest {

    private static final String URL = "/api/v1/infostripe";
    private static final String ENTRA = "https://entra.example";
    private static final String TOKENX = "https://tokenx.example";
    private static final String PAYLOAD = """
            {"type":"INFO","title":"  ","message":"Driftsmelding","start":null,"expires":null}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private InfostripeRepository repository;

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
        token("app", ENTRA, "entra-audience", Map.of("idtyp", "app", "NAVident", "Z999999", "groups", List.of("test-admin-group")));
        token("wrong-audience", ENTRA, "other", Map.of("NAVident", "Z999999", "groups", List.of("test-admin-group")));
        token("overage", ENTRA, "entra-audience", Map.of("NAVident", "Z999999", "hasgroups", true));
        when(jwtDecoder.decode("invalid")).thenThrow(new BadJwtException("Invalid test token"));
    }

    @Test
    void shouldRequireAuthenticationForReads() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("invalid"))).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("app"))).andExpect(status().isForbidden());
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("wrong-audience"))).andExpect(status().isForbidden());
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("tokenx")))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"reader", "tokenx", "app", "wrong-audience", "overage"})
    void shouldDenyAllWritesWithoutEntraAdminGroup(String token) throws Exception {
        for (var method : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE)) {
            mvc.perform(request(method, method.equals(HttpMethod.POST) ? URL : URL + "/1")
                            .headers(headers -> headers.setBearerAuth(token))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(PAYLOAD))
                    .andExpect(status().isForbidden());
        }
        assertThat(repository.count()).isZero();
    }

    @Test
    void shouldCreateUpdateAndDeleteAsAdmin() throws Exception {
        var id = create(PAYLOAD);
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value((int) id))
                .andExpect(jsonPath("$[0].title").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$[0].message").value("Driftsmelding"))
                .andExpect(jsonPath("$[0].type").value("INFO"));
        mvc.perform(put(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":987,"type":"SUCCESS","title":"  Ferdig  ","message":"Oppdatert"}
                                """))
                .andExpect(status().isNoContent());
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(jsonPath("$[0].id").value((int) id))
                .andExpect(jsonPath("$[0].title").value("Ferdig"))
                .andExpect(jsonPath("$[0].type").value("SUCCESS"));
        mvc.perform(delete(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin")))
                .andExpect(status().isNoContent());
        mvc.perform(delete(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(put(URL + "/{id}", id).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(PAYLOAD))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldFilterCurrentAndFutureStripesInDescendingIdOrder() throws Exception {
        var first = create(PAYLOAD);
        create("""
                {"type":"WARNING","message":"Utløpt","expires":"2000-01-01T10:00:00"}
                """);
        var future = create("""
                {"type":"ERROR","message":"Fremtidig","start":"2099-01-01T10:00:00"}
                """);
        var last = create(PAYLOAD);
        mvc.perform(get(URL).headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value((int) last))
                .andExpect(jsonPath("$[1].id").value((int) first));
        mvc.perform(get(URL).param("inkluderFremtidige", "true").headers(headers -> headers.setBearerAuth("reader")))
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value((int) last))
                .andExpect(jsonPath("$[1].id").value((int) future))
                .andExpect(jsonPath("$[1].start").value("2099-01-01T10:00:00"))
                .andExpect(jsonPath("$[2].id").value((int) first));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"type\":\"INFO\",\"message\":\" \"}",
            "{\"type\":\"OTHER\",\"message\":\"Driftsmelding\"}",
            "{\"type\":\"INFO\",\"message\":\"Driftsmelding\",\"start\":\"2099-01-01T00:00:00\",\"expires\":\"2000-01-01T00:00:00\"}"
    })
    void shouldRejectInvalidInput(String payload) throws Exception {
        mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        assertThat(repository.count()).isZero();
    }

    private long create(String payload) throws Exception {
        var response = mvc.perform(post(URL).headers(headers -> headers.setBearerAuth("admin"))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        return objectMapper.readTree(response.getContentAsString()).path("id").asLong();
    }

    private void token(String name, String issuer, String audience, Map<String, Object> claims) {
        when(jwtDecoder.decode(name)).thenReturn(Jwt.withTokenValue(name).header("alg", "RS256")
                .issuer(issuer).audience(List.of(audience)).claims(values -> values.putAll(claims)).build());
    }
}
