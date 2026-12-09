package no.nav.registre.varslingerservice.config;

import no.nav.dolly.libs.security.config.DollyHttpSecurity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import java.util.List;

import static java.util.Objects.nonNull;

@Configuration
class SecurityConfig {

    private static final String INFOSTRIPE = "/api/v1/infostripe";
    private static final String NYHET = "/api/v1/nyhet";

    private static boolean isDollyAdmin(Authentication authentication, String issuer, String audience, String adminGroup) {
        return isUser(authentication, issuer, audience, "NAVident")
                && !adminGroup.isBlank()
                && authentication instanceof JwtAuthenticationToken jwt
                && jwt.getTokenAttributes().get("groups") instanceof List<?> groups
                && groups.contains(adminGroup);
    }

    private static boolean isUser(Authentication authentication, String issuer, String audience, String userClaim) {
        return authentication instanceof JwtAuthenticationToken jwt
                && jwt.isAuthenticated()
                && !issuer.isBlank() && issuer.equals(jwt.getToken().getClaimAsString("iss"))
                && !audience.isBlank() && nonNull(jwt.getToken().getAudience())
                && jwt.getToken().getAudience().contains(audience)
                && !"app".equals(jwt.getTokenAttributes().get("idtyp"))
                && jwt.getTokenAttributes().get(userClaim) instanceof String userId
                && !userId.isBlank();
    }

    @Bean
    SecurityFilterChain filterChain(
            HttpSecurity httpSecurity,
            @Value("${spring.security.oauth2.resourceserver.aad.issuer-uri:}") String entraIssuer,
            @Value("${spring.security.oauth2.resourceserver.tokenx.issuer-uri:}") String tokenxIssuer,
            @Value("${AZURE_APP_CLIENT_ID:}") String entraAudience,
            @Value("${TOKEN_X_CLIENT_ID:}") String tokenxAudience,
            @Value("${infostripe.admin-group}") String adminGroup) throws Exception {
        var paths = PathPatternRequestMatcher.withDefaults();
        return httpSecurity
                .sessionManagement(sessionConfig -> sessionConfig.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(registry -> {
                    registry
                            .requestMatchers(paths.matcher(HttpMethod.GET, INFOSTRIPE), paths.matcher(HttpMethod.GET, NYHET), paths.matcher(HttpMethod.GET, NYHET + "/siste"))
                            .access((authentication, _) -> {
                                var user = authentication.get();
                                return new AuthorizationDecision(
                                        isUser(user, entraIssuer, entraAudience, "NAVident")
                                                || isUser(user, tokenxIssuer, tokenxAudience, "pid"));
                            })
                            .requestMatchers(paths.matcher(INFOSTRIPE), paths.matcher(INFOSTRIPE + "/**"), paths.matcher(NYHET), paths.matcher(NYHET + "/**"))
                            .access((authentication, request) -> new AuthorizationDecision(
                                    isDollyAdmin(authentication.get(), entraIssuer, entraAudience, adminGroup)));
                    DollyHttpSecurity.withDefaultHttpRequests().customize(registry);
                })
                .oauth2ResourceServer(oauth2RSConfig -> oauth2RSConfig.jwt(Customizer.withDefaults()))
                .build();
    }
}
