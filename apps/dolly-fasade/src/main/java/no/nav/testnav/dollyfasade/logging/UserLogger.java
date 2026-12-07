package no.nav.testnav.dollyfasade.logging;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface UserLogger {

    @Slf4j
    @Aspect
    @Component
    class OperationLoggingAspect {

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
                    .switchIfEmpty(Mono.just("Ukjent"));
        }
    }
}
