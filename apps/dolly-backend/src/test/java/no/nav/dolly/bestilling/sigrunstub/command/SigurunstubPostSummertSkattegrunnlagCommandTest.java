package no.nav.dolly.bestilling.sigrunstub.command;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import no.nav.dolly.bestilling.sigrunstub.dto.SigrunstubSummertskattegrunnlagRequest;
import no.nav.dolly.config.JsonMapperConfig;
import no.nav.testnav.libs.reactivecore.config.JacksonAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static no.nav.dolly.util.JacksonExchangeStrategyUtil.getJacksonStrategy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.util.ReflectionTestUtils.getField;

class SigurunstubPostSummertSkattegrunnlagCommandTest {

    private static final String URL = "/sigrunstub/api/v2/summertskattegrunnlag";

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Test
    void shouldPostRequiredSpecificationTypesExactlyOnce() {

        var jsonMapper = new JsonMapperConfig(new JacksonAutoConfiguration().dollyDateTimeModule()).jsonMapper();
        var request = jsonMapper.readValue("""
                {
                  "summertskattegrunnlag": [
                    {
                      "personidentifikator": "test-ident",
                      "inntektsaar": "2024",
                      "grunnlag": [
                        {
                          "beloep": 9500000,
                          "kategori": "inntekt",
                          "spesifisering": [{"type": "LoennOgTilsvarendeYtelser"}]
                        },
                        {
                          "beloep": 600000,
                          "spesifisering": [{"type": "Aksjesparekonto"}]
                        }
                      ]
                    }
                  ]
                }
                """, SigrunstubSummertskattegrunnlagRequest.class);
        var grunnlag = request.getSummertskattegrunnlag().getFirst().getGrunnlag();
        assertThat(getField(grunnlag.getFirst().getSpesifisering().getFirst(), "type"))
                .isEqualTo("LoennOgTilsvarendeYtelser");
        assertThat(getField(grunnlag.get(1).getSpesifisering().getFirst(), "type"))
                .isEqualTo("Aksjesparekonto");

        wireMock.stubFor(post(urlEqualTo(URL)).willReturn(ok()));
        var webClient = WebClient.builder()
                .baseUrl(wireMock.baseUrl())
                .exchangeStrategies(getJacksonStrategy(jsonMapper))
                .build();

        StepVerifier.create(new SigurunstubPostSummertSkattegrunnlagCommand(webClient, request, "test-token").call())
                .assertNext(response -> assertThat(response.getStatus()).isEqualTo(HttpStatus.OK))
                .expectComplete()
                .verify(Duration.ofSeconds(10));

        wireMock.verify(1, postRequestedFor(urlEqualTo(URL)));
        var body = wireMock.getAllServeEvents().getFirst().getRequest().getBodyAsString();
        var strictJsonMapper = JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
        var postedGrunnlag = strictJsonMapper.readTree(body).path("summertskattegrunnlag").get(0).path("grunnlag");
        assertThat(postedGrunnlag.get(0).path("spesifisering").get(0).path("type").asString())
                .isEqualTo("LoennOgTilsvarendeYtelser");
        assertThat(postedGrunnlag.get(1).path("spesifisering").get(0).path("type").asString())
                .isEqualTo("Aksjesparekonto");
    }
}
