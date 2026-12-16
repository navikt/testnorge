package no.nav.dolly.config;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.sigrunstub.spesifisering.Spesifisering;
import no.nav.testnav.libs.reactivecore.config.ApplicationProperties;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;


@Configuration
public class OpenApiConfig implements WebFilter {

    @Bean
    public OpenApiCustomizer sigrunstubSpesifiseringTypes() {
        return openApi -> {
            if (isNull(openApi.getComponents()) || isNull(openApi.getComponents().getSchemas())) {
                return;
            }

            var schemas = openApi.getComponents().getSchemas();
            for (var subtype : Spesifisering.class.getAnnotation(JsonSubTypes.class).value()) {
                var schemaName = subtype.value().getAnnotation(io.swagger.v3.oas.annotations.media.Schema.class).name();
                Schema<?> schema = schemas.get(schemaName);
                if (nonNull(schema)) {
                    schema.setTitle(schemaName);
                    var typeSchema = new StringSchema()
                            .description("Alltid \"" + subtype.name() + "\"")
                            ._enum(List.of(subtype.name()))
                            .example(subtype.name());
                    schema.addProperty("type", typeSchema);
                    if (nonNull(schema.getAllOf())) {
                        schema.getAllOf().stream()
                                .filter(part -> nonNull(part.getProperties()) && part.getProperties().containsKey("type"))
                                .forEach(part -> part.addProperty("type", typeSchema));
                    }
                }
            }
        };
    }

    @Bean
    public OpenAPI openApi(ApplicationProperties applicationProperties) {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearer-jwt", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .in(SecurityScheme.In.HEADER)
                        .name("Authorization")
                ))
                .addSecurityItem(
                        new SecurityRequirement().addList("bearer-jwt", Arrays.asList("read", "write")))
                .info(new Info()
                        .title(applicationProperties.getName())
                        .version(applicationProperties.getVersion())
                        .description(applicationProperties.getDescription()
                                     + "\n\n[Kontakt Team Dolly på Slack]"
                                     + "(https://nav-it.slack.com/archives/CA3P9NGA2)")
                        .contact(new Contact()
                                .url("https://dolly.ekstern.dev.nav.no/login")
                                .email("dolly@nav.no")
                                .name("Team Dolly")
                        )
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")
                        )
                );
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (exchange.getRequest().getURI().getPath().equals("/swagger")) {
            return chain
                    .filter(exchange.mutate()
                            .request(exchange.getRequest()
                                    .mutate().path("/swagger-ui.html").build())
                            .build());
        }

        return chain.filter(exchange);
    }
}