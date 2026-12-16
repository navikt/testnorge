package no.nav.testnav.dollyfasade.logging;

import no.nav.dolly.libs.security.config.ReactiveRequestContext;
import no.nav.testnav.dollyfasade.consumer.NomApiConsumer;
import no.nav.testnav.dollyfasade.dto.NomApiDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import static java.util.Objects.nonNull;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserLoggerTest {

    @Mock
    private NomApiConsumer nomApiConsumer;

    private final AtomicBoolean subscribed = new AtomicBoolean();
    private LoggedOperations operations;

    @BeforeEach
    void setUp() {
        var factory = new AspectJProxyFactory(new LoggedOperations(subscribed));
        factory.addAspect(new UserLogger.OperationLoggingAspect(nomApiConsumer));
        operations = factory.getProxy();
    }

    @Test
    void shouldPreferTokenIdentityOverHeader() {
        withRequest(operations.mono()
                        .doOnNext(value -> assertThat(value).isEqualTo("result"))
                        .then(), "Z123456", "Z654321").block(Duration.ofSeconds(5));

        assertThat(subscribed).isTrue();
        verifyNoInteractions(nomApiConsumer);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void shouldUseNormalizedHeaderWhenTokenIdentityIsMissingOrBlank(String tokenIdentity) {
        when(nomApiConsumer.getNavIdent("Z123456")).thenReturn(Mono.just(nomResponse("Z123456")));

        withRequest(operations.mono()
                        .doOnNext(value -> assertThat(value).isEqualTo("result"))
                        .then(), tokenIdentity, "z123456").block(Duration.ofSeconds(5));

        assertThat(subscribed).isTrue();
        verify(nomApiConsumer).getNavIdent("Z123456");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void shouldRejectMissingOrBlankHeaderWithoutCallingNom(String header) {
        assertThatThrownBy(() -> withRequest(operations.mono().then(), null, header)
                .block(Duration.ofSeconds(5)))
                .satisfies(error -> assertBadRequest(error,
                        "Nav-Ident header må angis når brukerdata mangler i sikkerhetstoken."));

        assertThat(subscribed).isFalse();
        verifyNoInteractions(nomApiConsumer);
    }

    @ParameterizedTest
    @MethodSource("invalidNomResponses")
    void shouldRejectMissingOrMismatchedNomIdentity(NomApiDTO response) {
        when(nomApiConsumer.getNavIdent("Z123456")).thenReturn(Mono.just(response));

        assertThatThrownBy(() -> withRequest(operations.mono().then(), null, "Z123456")
                .block(Duration.ofSeconds(5)))
                .satisfies(error -> assertBadRequest(error,
                        "Ugyldig Nav-Ident header angitt for identifikasjon av bruker."));

        assertThat(subscribed).isFalse();
    }

    @Test
    void shouldRejectEmptyNomResponse() {
        when(nomApiConsumer.getNavIdent("Z123456")).thenReturn(Mono.empty());

        assertThatThrownBy(() -> withRequest(operations.mono().then(), null, "Z123456")
                .block(Duration.ofSeconds(5)))
                .satisfies(error -> assertBadRequest(error,
                        "Ugyldig Nav-Ident header angitt for identifikasjon av bruker."));

        assertThat(subscribed).isFalse();
    }

    @Test
    void shouldPropagateNomFailureWithoutSubscribingToOperation() {
        var failure = new IllegalStateException("NOM unavailable");
        when(nomApiConsumer.getNavIdent("Z123456")).thenReturn(Mono.error(failure));

        assertThatThrownBy(() -> withRequest(operations.mono().then(), null, "Z123456")
                .block(Duration.ofSeconds(5)))
                .isSameAs(failure);

        assertThat(subscribed).isFalse();
    }

    @Test
    void shouldPreserveFluxValuesAfterHeaderValidation() {
        when(nomApiConsumer.getNavIdent("Z123456")).thenReturn(Mono.just(nomResponse("Z123456")));

        withRequest(operations.flux()
                        .collectList()
                        .doOnNext(values -> assertThat(values).containsExactly("first", "second"))
                        .then(), null, "Z123456").block(Duration.ofSeconds(5));

        assertThat(subscribed).isTrue();
    }

    @Test
    void shouldInterceptMethodLevelAnnotation() {
        var factory = new AspectJProxyFactory(new MethodLoggedOperations(subscribed));
        factory.addAspect(new UserLogger.OperationLoggingAspect(nomApiConsumer));
        MethodLoggedOperations proxy = factory.getProxy();

        assertThatThrownBy(() -> withRequest(proxy.mono().then(), null, null)
                .block(Duration.ofSeconds(5)))
                .isInstanceOf(ResponseStatusException.class);

        assertThat(subscribed).isFalse();
        verifyNoInteractions(nomApiConsumer);
    }

    private Mono<Void> withRequest(Mono<Void> operation, String tokenIdentity, String header) {
        var request = MockServerHttpRequest.get("/");
        if (nonNull(header)) {
            request.header("Nav-Ident", header);
        }
        var jwt = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .subject("caller");
        if (nonNull(tokenIdentity)) {
            jwt.claim("NAVident", tokenIdentity);
        }

        return new ReactiveRequestContext()
                .filter(MockServerWebExchange.from(request.build()), _ -> operation)
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(
                        new JwtAuthenticationToken(jwt.build())));
    }

    private static void assertBadRequest(Throwable error, String reason) {
        assertThat(error).isInstanceOfSatisfying(ResponseStatusException.class, exception -> {
            assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(exception.getReason()).isEqualTo(reason);
        });
    }

    private static NomApiDTO nomResponse(String navIdent) {
        return NomApiDTO.builder()
                .data(NomApiDTO.Data.builder()
                        .ressurs(NomApiDTO.Ressurs.builder().navident(navIdent).build())
                        .build())
                .build();
    }

    private static Stream<NomApiDTO> invalidNomResponses() {
        return Stream.of(new NomApiDTO(),
                NomApiDTO.builder().data(new NomApiDTO.Data()).build(),
                nomResponse(null),
                nomResponse("Z654321"));
    }

    @UserLogger
    public static class LoggedOperations {

        private final AtomicBoolean subscribed;

        public LoggedOperations(AtomicBoolean subscribed) {
            this.subscribed = subscribed;
        }

        public Mono<String> mono() {
            return Mono.defer(() -> {
                subscribed.set(true);
                return Mono.just("result");
            });
        }

        public Flux<String> flux() {
            return Flux.defer(() -> {
                subscribed.set(true);
                return Flux.just("first", "second");
            });
        }
    }

    public static class MethodLoggedOperations {

        private final AtomicBoolean subscribed;

        public MethodLoggedOperations(AtomicBoolean subscribed) {
            this.subscribed = subscribed;
        }

        @UserLogger
        public Mono<String> mono() {
            return Mono.defer(() -> {
                subscribed.set(true);
                return Mono.just("result");
            });
        }
    }
}
