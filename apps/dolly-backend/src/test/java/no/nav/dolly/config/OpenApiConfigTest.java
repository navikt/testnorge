package no.nav.dolly.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.RsSummertSkattegrunnlag;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Spesifisering;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void shouldShowActualDiscriminatorValuesForAllSigrunstubSpecifications() {

        var schemas = new ModelConverters().readAll(RsSummertSkattegrunnlag.class);
        var openApi = new OpenAPI().components(new Components().schemas(schemas));

        config.sigrunstubSpesifiseringTypes().customise(openApi);

        for (var subtype : Spesifisering.class.getAnnotation(JsonSubTypes.class).value()) {
            var schemaName = subtype.value().getAnnotation(io.swagger.v3.oas.annotations.media.Schema.class).name();
            assertThat(schemas).containsKey(schemaName);
            Schema<?> schema = schemas.get(schemaName);
            assertThat(schema.getTitle()).as(schemaName).isEqualTo(schemaName);
            var type = schema.getProperties().get("type");
            assertThat(type.getDescription()).isEqualTo("Alltid \"" + subtype.name() + "\"");
            assertThat(type.getExample()).as(schemaName).isEqualTo(subtype.name());
            assertThat(type.getEnum()).isEqualTo(List.of(subtype.name()));
            assertThat(schema.getAllOf()).as(schemaName).anySatisfy(part -> {
                Schema<?> composedSchema = part;
                assertThat(composedSchema.getProperties()).containsKey("type");
                var composedType = composedSchema.getProperties().get("type");
                assertThat(composedType.getDescription()).isEqualTo("Alltid \"" + subtype.name() + "\"");
                assertThat(composedType.getExample()).isEqualTo(subtype.name());
                assertThat(composedType.getEnum()).isEqualTo(List.of(subtype.name()));
            });
        }

        Schema<?> kjoeretoey = schemas.get("Kjoeretoey");
        assertThat(kjoeretoey.getAllOf()).anySatisfy(schema ->
                assertThat(schema.getProperties()).containsKeys("registreringsnummer", "beloep"));
        Schema<?> konto = schemas.get("Konto");
        assertThat(konto.getAllOf()).anySatisfy(schema ->
                assertThat(schema.getProperties()).containsKeys("innskudd", "bankensNavn"));
    }

    @Test
    void shouldHandleOpenApiWithoutSigrunstubSchemas() {

        var customizer = config.sigrunstubSpesifiseringTypes();

        assertThatCode(() -> customizer.customise(new OpenAPI())).doesNotThrowAnyException();
        assertThatCode(() -> customizer.customise(new OpenAPI().components(new Components())))
                .doesNotThrowAnyException();
        var openApi = new OpenAPI().components(new Components()
                .addSchemas("Unrelated", new StringSchema()));
        customizer.customise(openApi);
        assertThat(openApi.getComponents().getSchemas()).containsOnlyKeys("Unrelated");
    }
}
