package no.nav.dolly.proxy.route;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.proxy.auth.AuthenticationFilterService;
import no.nav.dolly.proxy.config.Consumers;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.builder.Buildable;
import org.springframework.cloud.gateway.route.builder.PredicateSpec;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.util.function.Function;

@Component
@RequiredArgsConstructor
class EregDolly {

    private final Consumers consumers;
    private final AuthenticationFilterService authenticationFilterService;

    Function<PredicateSpec, Buildable<Route>> build(@NonNull SpecialCase env) {

        var serverProperties = getServerProperties(env);
        var authenticationFilter = authenticationFilterService
                .getTrygdeetatenAuthenticationFilter(serverProperties);

        return spec -> spec
                .path("/ereg-dolly/%s/**".formatted(env.code))
                .filters(f -> f
                        .stripPrefix(2)
                        .filter(authenticationFilter))
                .uri(serverProperties.getUrl());

    }

    private ServerProperties getServerProperties(SpecialCase env) {
        return switch (env) {
            case Q1 -> consumers.getEregDollyQ1();
            case Q2 -> consumers.getEregDollyQ2();
            case Q4 -> consumers.getEregDollyQ4();
        };
    }

    @RequiredArgsConstructor
    enum SpecialCase {
        Q1("q1"),
        Q2("q2"),
        Q4("q4");

        private final String code;
    }

}
