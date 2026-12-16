package no.nav.testnav.dollyfasade.provider;

import no.nav.dolly.libs.test.DollySpringBootTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.reactive.server.WebTestClient;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

@DollySpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OpenApiDocumentationTest {

    @Autowired
    private WebTestClient webTestClient;

    private JsonNode document;

    @BeforeAll
    void fetchDocumentation() {
        document = webTestClient.mutate()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(4 * 1024 * 1024))
                .build()
                .get()
                .uri("/v3/api-docs")
                .exchange()
                .expectStatus().isOk()
                .expectBody(JsonNode.class)
                .returnResult().getResponseBody();
        assertThat(document).isNotNull();
    }

    @Test
    void shouldDocumentSharedErrorsForEveryForwardedEndpoint() {
        var operationCount = 0;
        for (var path : document.path("paths")) {
            for (var operation : path) {
                if (!operation.has("operationId")) {
                    continue;
                }
                operationCount++;
                var responses = operation.path("responses");
                assertThat(responses.has("200"))
                        .as("Success response for %s", operation.path("operationId").asString())
                        .isTrue();
                for (var status : new String[]{"400", "502", "504"}) {
                    assertThat(responses.path(status).path("description").asString()).isNotBlank();
                    assertThat(responses.path(status).path("content")
                            .path("application/problem+json").path("schema").path("$ref").asString())
                            .isEqualTo("#/components/schemas/ProblemDetail");
                }
                assertThat(responses.has("401")).isTrue();
                assertThat(responses.has("403")).isTrue();
                assertThat(responses.has("default")).isFalse();
            }
        }
        assertThat(operationCount).isPositive();
    }

    @ParameterizedTest
    @CsvSource({
            "post, /api/v1/dolly/bestilling/gruppe/{gruppeId}",
            "post, /api/v1/dolly/bestilling/gruppe/{gruppeId}/fraidenter",
            "post, /api/v1/dolly/bestilling/gruppe/{gruppeId}/importfrapdl",
            "put, /api/v1/dolly/gjenopprett/gruppe/{gruppeId}",
            "put, /api/v1/dolly/gjenopprett/ident/{ident}",
            "put, /api/v1/dolly/gjenopprett/bestilling/{bestillingId}",
            "put, /api/v1/dolly/leggtilendre/gruppe/{gruppeId}",
            "put, /api/v1/dolly/leggtilendre/ident/{ident}"
    })
    void shouldDocumentOrderIdsRatherThanDownstreamStatusObjects(String method, String path) {
        var responses = responses(method, path);
        var schema = responses.path("200").path("content").path("application/json").path("schema");

        assertThat(schema.path("type").asString()).as("Responses: %s", responses).isEqualTo("integer");
        assertThat(schema.path("format").asString()).isEqualTo("int64");
        assertThat(responses.has("201")).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "delete, /api/v1/dolly/bestilling/{bestillingId}",
            "put, /api/v1/dolly/bestilling/{bestillingId}/stop",
            "delete, /api/v1/gruppe/{gruppeId}",
            "delete, /api/v1/person/ident/{ident}"
    })
    void shouldDocumentEmptySuccessBodies(String method, String path) {
        assertThat(responses(method, path).path("200").has("content")).isFalse();
    }

    @ParameterizedTest
    @CsvSource({
            "post, /api/v1/ident/validerflere, ValideringResponseDTO",
            "post, /api/v1/ident/eksistens, AvailibilityResponseDTO",
            "get, /api/v1/naviger/dollyperson/fragment, IdentdataDTO",
            "get, /api/v1/search/typer, Kategori",
            "get, /api/v1/bestilling/maler/brukerId/{brukerId}, RsMalBestilling"
    })
    void shouldPreserveArrayResponseSchemas(String method, String path, String itemSchema) {
        var schema = responses(method, path).path("200").path("content").path("application/json").path("schema");

        assertThat(schema.path("type").asString()).as("Responses: %s", responses(method, path)).isEqualTo("array");
        assertThat(schema.path("items").path("$ref").asString())
                .isEqualTo("#/components/schemas/" + itemSchema);
    }

    @Test
    void shouldDocumentGroupCreationAsFacadeResponse() {
        var responses = responses("post", "/api/v1/gruppe");

        assertThat(responses.path("200").path("content").path("application/json")
                .path("schema").path("$ref").asString())
                .as("Responses: %s", responses)
                .isEqualTo("#/components/schemas/RsTestgruppe");
        assertThat(responses.has("201")).isFalse();
    }

    @Test
    void shouldDocumentPdlBulkResponseAsOpenJsonObject() {
        var schema = responses("get", "/api/v1/person/identer")
                .path("200").path("content").path("application/json").path("schema");

        assertThat(schema.path("type").asString()).isEqualTo("object");
        assertThat(schema.path("additionalProperties").asBoolean()).isTrue();
    }

    @Test
    void shouldDocumentNotFoundAsProblemDetail() {
        var response = responses("get", "/api/v1/dolly/bestilling/{bestillingId}").path("404");

        assertThat(response.path("description").asString()).contains("Bestillingen");
        assertThat(response.path("content").path("application/problem+json")
                .path("schema").path("$ref").asString())
                .isEqualTo("#/components/schemas/ProblemDetail");
    }

    @Test
    void shouldDocumentEndpointSpecificBadRequestExample() {
        var response = responses("post", "/api/v1/dolly/bestilling/gruppe/{gruppeId}/fraidenter").path("400");

        assertThat(response.path("description").asString()).contains("Ingen identer");
        assertThat(response.path("content").path("application/problem+json")
                .path("examples").path("Ingen tilgjengelige identer").path("value").path("detail").asString())
                .isEqualTo("Ingen av identene er tilgjengelig for oppretting");
    }

    private JsonNode responses(String method, String path) {
        var responses = document.path("paths").path(path).path(method).path("responses");
        assertThat(responses.isMissingNode()).as("%s %s", method, path).isFalse();
        return responses;
    }
}
