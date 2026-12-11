package no.nav.testnav.dollyfasade.logging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.libs.security.config.ReactiveRequestContext;
import no.nav.testnav.dollyfasade.consumer.NomApiConsumer;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Locale;

import static java.util.Objects.isNull;
import static no.nav.testnav.libs.reactivecore.web.WebClientHeader.USER_ID;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface UserLogger {

    @Slf4j
    @Aspect
    @Component
    @RequiredArgsConstructor
    class OperationLoggingAspect {

        private static final String ALTERNATIV_BRUKER_ID =
                "%s header må angis når brukerdata mangler i sikkerhetstoken.".formatted(USER_ID);
        private static final String UGYLDIG_BRUKER_ID =
                "Ugyldig %s header angitt for identifikasjon av bruker.".formatted(USER_ID);

        private final NomApiConsumer nomApiConsumer;

        @Around("@annotation(no.nav.testnav.dollyfasade.logging.UserLogger)"
                + " || @within(no.nav.testnav.dollyfasade.logging.UserLogger)")
        public Object logOperation(ProceedingJoinPoint joinPoint) throws Throwable {

            var operation = joinPoint.getSignature().toShortString();
            var result = joinPoint.proceed();

            if (result instanceof Mono<?> mono) {
                return getNavIdent()
                        .flatMap(navIdent -> {
                            log.info("Operation {} called by {}", operation, navIdent);
                            return mono;
                        });
            }

            if (result instanceof Flux<?> flux) {
                return getNavIdent()
                        .flatMapMany(navIdent -> {
                            log.info("Operation {} called by {}", operation, navIdent);
                            return flux;
                        });
            }

            return result;
        }

        private Mono<String> getNavIdent() {

            return ReactiveSecurityContextHolder.getContext()
                    .mapNotNull(SecurityContext::getAuthentication)
                    .filter(JwtAuthenticationToken.class::isInstance)
                    .map(JwtAuthenticationToken.class::cast)
                    .map(JwtAuthenticationToken::getTokenAttributes)
                    .mapNotNull(map -> (String) map.get("NAVident"))
                    .filter(StringUtils::isNotBlank)
                    .switchIfEmpty(getUserId());
        }

        private Mono<String> getUserId() {

            return ReactiveRequestContext.getContext()
                    .flatMap(context -> {
                        if (isBlank(context.getHeaders().getFirst(USER_ID))) {
                            return Mono.error(new ResponseStatusException(
                                    BAD_REQUEST,
                                    ALTERNATIV_BRUKER_ID));
                        } else {
                            return Mono.just(context.getHeaders().getFirst(USER_ID));
                        }
                    })
                    .map(userId -> userId.toUpperCase(Locale.ROOT))
                    .flatMap(userId -> nomApiConsumer.getNavIdent(userId)
                            .switchIfEmpty(Mono.error(new ResponseStatusException(
                                    BAD_REQUEST,
                                    UGYLDIG_BRUKER_ID)))
                            .flatMap(response -> {
                                if (isNull(response.getData()) || isNull(response.getData().getRessurs()) ||
                                    !userId.equals(response.getData().getRessurs().getNavident())) {
                                    return Mono.error(new ResponseStatusException(
                                            BAD_REQUEST,
                                            UGYLDIG_BRUKER_ID));
                                } else {
                                    return Mono.just(response.getData().getRessurs().getNavident());
                                }
                            }));
        }
    }
}
