package no.nav.dolly.proxy.route;

import lombok.RequiredArgsConstructor;
import no.nav.dolly.proxy.auth.AuthenticationFilterService;
import no.nav.dolly.proxy.config.Consumers;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.builder.Buildable;
import org.springframework.cloud.gateway.route.builder.PredicateSpec;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.function.Function;

import static java.util.Objects.nonNull;

@Component
@RequiredArgsConstructor
class Aareg {

    static final String DELETE_ROLE = "aareg-delete";

    private final Consumers consumers;
    private final AuthenticationFilterService authenticationFilterService;

    Function<PredicateSpec, Buildable<Route>> buildDelete(SpecialCase env) {
        var target = getServerProperties(env, true);
        var upstreamAuthentication = authenticationFilterService.getTrygdeetatenAuthenticationFilter(target);
        return spec -> spec
                .path("/aareg/%s/api/v1/arbeidsforhold/{target:arbeidstaker|[1-9][0-9]*}".formatted(env.code))
                .and()
                .method(HttpMethod.DELETE)
                .filters(filters -> filters.filter((exchange, chain) -> exchange.getPrincipal()
                                .ofType(JwtAuthenticationToken.class)
                                .filter(Aareg::mayDelete)
                                .hasElement()
                                .flatMap(allowed -> {
                                    if (!allowed) {
                                        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
                                        return exchange.getResponse().setComplete();
                                    }
                                    return Mono.defer(() -> {
                                        var request = exchange.getRequest();
                                        if (request.getPath().value().endsWith("/arbeidstaker")) {
                                            var identer = request.getHeaders().getOrEmpty("Nav-Personident");
                                            if (identer.size() != 1 || !identer.getFirst().matches("[0-9]{11}|[0-9]{13}")) {
                                                exchange.getResponse().setStatusCode(HttpStatus.BAD_REQUEST);
                                                return exchange.getResponse().setComplete();
                                            }
                                        }
                                        return chain.filter(exchange);
                                    });
                                }))
                        .stripPrefix(2)
                        .filter(upstreamAuthentication))
                .uri(target.getUrl());
    }

    static boolean mayDelete(JwtAuthenticationToken authentication) {
        var token = authentication.getToken();
        return nonNull(token.getIssuer())
                && "login.microsoftonline.com".equals(token.getIssuer().getHost())
                && "app".equals(token.getClaims().get("idtyp"))
                && token.getClaims().get("roles") instanceof Collection<?> roles
                && roles.contains(DELETE_ROLE);
    }

    Function<PredicateSpec, Buildable<Route>> build(@NonNull SpecialCase env, boolean writeable) {

        var serverProperties = getServerProperties(env, writeable);
        var url = serverProperties.getUrl();
        var authenticationFilter = authenticationFilterService
                .getTrygdeetatenAuthenticationFilter(serverProperties);

        if (writeable) {
            return spec -> spec
                    .path("/aareg/%s/**".formatted(env.code))
                    .and()
                    .method(HttpMethod.POST, HttpMethod.PUT)
                    .filters(f -> f
                            .stripPrefix(2)
                            .filter(authenticationFilter)
                    )
                    .uri(url);
        } else {
            return spec -> spec
                    .path("/aareg/%s/**".formatted(env.code))
                    .and()
                    .method(HttpMethod.GET)
                    .filters(f -> f
                            .stripPrefix(2)
                            .filter(authenticationFilter)
                    )
                    .uri(url);
        }

    }

    ServerProperties getServerProperties(SpecialCase env, boolean writeable) {
        if (writeable) {
            return switch (env) {
                case Q1 -> consumers.getAaregVedlikeholdQ1();
                case Q2 -> consumers.getAaregVedlikeholdQ2();
                case Q4 -> consumers.getAaregVedlikeholdQ4();
            };
        }
        return switch (env) {
            case Q1 -> consumers.getAaregServicesQ1();
            case Q2 -> consumers.getAaregServicesQ2();
            case Q4 -> consumers.getAaregServicesQ4();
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
