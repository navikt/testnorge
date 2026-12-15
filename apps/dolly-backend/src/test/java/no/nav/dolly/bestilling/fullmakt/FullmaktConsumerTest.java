package no.nav.dolly.bestilling.fullmakt;

import no.nav.dolly.bestilling.AbstractConsumerTest;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.fullmakt.RsFullmakt;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.badRequest;
import static com.github.tomakehurst.wiremock.client.WireMock.delete;
import static com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.noContent;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.assertj.core.api.Assertions.assertThat;

class FullmaktConsumerTest extends AbstractConsumerTest {

    private static final String FULLMAKTSGIVER = "12345611111";
    private static final String FULLMEKTIG = "12345622222";
    private static final String FULLMAKT_UUID = "3f2c8f4e-1b7a-4c2e-9a51-2d6f0e8b7c11";
    private static final String POST_URL = "(.*)/fullmakt/api/v2/ekstern/fullmakt";

    @Autowired
    private FullmaktConsumer fullmaktConsumer;

    @Test
    void shouldCreateFullmaktWithV2Request() {

        stubFor(post(urlPathMatching(POST_URL))
                .willReturn(aResponse()
                        .withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"fullmaktId": "%s", "fullmaktsgiver": "%s", "fullmektig": "%s"}
                                """.formatted(FULLMAKT_UUID, FULLMAKTSGIVER, FULLMEKTIG))));

        StepVerifier.create(fullmaktConsumer.createFullmaktData(List.of(fullmakt()), FULLMAKTSGIVER))
                .assertNext(response -> assertThat(response.getStatus()).isNull())
                .verifyComplete();

        verify(postRequestedFor(urlPathMatching(POST_URL))
                .withHeader("fnr", equalTo(FULLMAKTSGIVER))
                .withRequestBody(equalToJson("""
                        {
                          "fullmektigFnr": "%s",
                          "fullmektigNavn": "Fornavn Etternavn",
                          "omraade": [{"tema": "AAP", "handling": ["LES"]}],
                          "gyldigFraOgMed": "2026-01-01",
                          "gyldigTilOgMed": "2027-01-01"
                        }
                        """.formatted(FULLMEKTIG)))
                .withRequestBody(matchingJsonPath("$.fullmaktsgiver", absent())));
    }

    @Test
    void shouldReturnErrorStatusWhenCreateFails() {

        stubFor(post(urlPathMatching(POST_URL))
                .willReturn(badRequest()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"message\": \"En identisk fullmakt finnes fra før.\"}")));

        StepVerifier.create(fullmaktConsumer.createFullmaktData(List.of(fullmakt()), FULLMAKTSGIVER))
                .assertNext(response -> {
                    assertThat(response.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(response.getMelding()).contains("finnes fra før");
                })
                .verifyComplete();
    }

    @Test
    void shouldNotCallFullmaktWhenFullmektigsNavnIsMissing() {

        var fullmakt = fullmakt();
        fullmakt.setFullmektigsNavn(null);

        StepVerifier.create(fullmaktConsumer.createFullmaktData(List.of(fullmakt), FULLMAKTSGIVER))
                .assertNext(response -> assertThat(response.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST))
                .verifyComplete();

        verify(0, postRequestedFor(urlPathMatching(POST_URL)));
    }

    @Test
    void shouldDeleteFullmaktByUuid() {

        stubFor(delete(urlPathMatching("(.*)/fullmakt/api/v2/ekstern/fullmakt/" + FULLMAKT_UUID))
                .willReturn(noContent()));

        StepVerifier.create(fullmaktConsumer.deleteFullmaktData(FULLMAKTSGIVER, FULLMAKT_UUID))
                .assertNext(status -> assertThat(status.value()).isEqualTo(204))
                .verifyComplete();

        verify(deleteRequestedFor(urlPathMatching("(.*)/fullmakt/api/v2/ekstern/fullmakt/" + FULLMAKT_UUID))
                .withHeader("fnr", equalTo(FULLMAKTSGIVER)));
    }

    private static RsFullmakt fullmakt() {

        return RsFullmakt.builder()
                .fullmaktsgiver(FULLMAKTSGIVER)
                .fullmektig(FULLMEKTIG)
                .fullmektigsNavn("Fornavn Etternavn")
                .omraade(List.of(RsFullmakt.Omraade.builder()
                        .tema("AAP")
                        .handling(List.of("LES"))
                        .build()))
                .gyldigFraOgMed(LocalDateTime.of(2026, 1, 1, 6, 0))
                .gyldigTilOgMed(LocalDateTime.of(2027, 1, 1, 6, 0))
                .build();
    }
}
