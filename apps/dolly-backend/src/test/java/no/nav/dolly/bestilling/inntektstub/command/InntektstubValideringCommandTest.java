package no.nav.dolly.bestilling.inntektstub.command;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import no.nav.dolly.bestilling.inntektstub.domain.Inntekt;
import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.dolly.config.JsonMapperConfig;
import no.nav.testnav.libs.reactivecore.config.JacksonAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.test.StepVerifier;

import java.time.Duration;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static no.nav.dolly.util.JacksonExchangeStrategyUtil.getJacksonStrategy;
import static org.assertj.core.api.Assertions.assertThat;

class InntektstubValideringCommandTest {

    private static final String URL = "/inntektstub/api/v2/valider";

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Test
    void shouldPostFlatRequestAndReadAllowedValuesIncludingBooleans() {

        wireMock.stubFor(post(urlEqualTo(URL)).willReturn(okJson("""
                {
                  "beskrivelse": ["fastloenn", "bonus"],
                  "inngaarIGrunnlagForTrekk": [true, false],
                  "antall": ["<TOM>", "<UTFYLT>"]
                }
                """)));

        StepVerifier.create(command().call())
                .assertNext(result -> {
                    assertThat(result.get("beskrivelse")).containsExactly("fastloenn", "bonus");
                    assertThat(result.get("inngaarIGrunnlagForTrekk")).containsExactly("true", "false");
                    assertThat(result.get("antall")).containsExactly("<TOM>", "<UTFYLT>");
                })
                .expectComplete()
                .verify(Duration.ofSeconds(10));

        wireMock.verify(1, postRequestedFor(urlEqualTo(URL))
                .withHeader("Authorization", equalTo("Bearer test-token"))
                .withRequestBody(matchingJsonPath("$.maaned", equalTo("2025-01")))
                .withRequestBody(matchingJsonPath("$.inntektstype", equalTo("LOENNSINNTEKT")))
                .withRequestBody(matchingJsonPath("$.inngaarIGrunnlagForTrekk", equalTo("false")))
                .withRequestBody(matchingJsonPath("$.antall", equalTo("0.0"))));
    }

    @Test
    void shouldPropagateBadRequestWithoutRetryOrSuccessShapedFallback() {

        wireMock.stubFor(post(urlEqualTo(URL)).willReturn(aResponse().withStatus(400)
                .withHeader("Content-Type", "application/json")
                .withBody("{\"field\":\"maaned\",\"message\":\"Ugyldig måned\"}")));

        StepVerifier.create(command().call())
                .expectError(WebClientResponseException.BadRequest.class)
                .verify(Duration.ofSeconds(10));

        wireMock.verify(1, postRequestedFor(urlEqualTo(URL)));
    }

    @Test
    void shouldRejectEmptyValidationResponse() {

        wireMock.stubFor(post(urlEqualTo(URL)).willReturn(aResponse().withStatus(204)));

        StepVerifier.create(command().call())
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("tomt svar"))
                .verify(Duration.ofSeconds(10));
    }

    private InntektstubValideringCommand command() {

        var jsonMapper = new JsonMapperConfig(new JacksonAutoConfiguration().dollyDateTimeModule()).jsonMapper();
        var webClient = WebClient.builder()
                .baseUrl(wireMock.baseUrl())
                .exchangeStrategies(getJacksonStrategy(jsonMapper))
                .build();
        var request = ValideringRequest.builder()
                .maaned("2025-01")
                .inntektstype(Inntekt.InntektType.LOENNSINNTEKT)
                .inngaarIGrunnlagForTrekk(false)
                .beskrivelse("fastloenn")
                .antall("0.0")
                .build();
        return new InntektstubValideringCommand(webClient, request, "test-token");
    }
}
