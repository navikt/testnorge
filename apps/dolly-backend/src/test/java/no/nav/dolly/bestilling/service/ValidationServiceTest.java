package no.nav.dolly.bestilling.service;

import no.nav.dolly.bestilling.ClientRegister;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ValidationServiceTest {

    private final ClientRegister firstRegister = mock(ClientRegister.class);
    private final ClientRegister secondRegister = mock(ClientRegister.class);
    private final ValidationService service = new ValidationService(List.of(firstRegister, secondRegister));
    private final RsDollyUtvidetBestilling bestilling = new RsDollyUtvidetBestilling();

    @Test
    void shouldCompleteWithoutValidationErrors() {

        when(firstRegister.validate(bestilling)).thenReturn(Mono.empty());
        when(secondRegister.validate(bestilling)).thenReturn(Mono.just(" "));

        StepVerifier.create(service.validate(bestilling)).verifyComplete();
    }

    @Test
    void shouldRejectBestillingWithAllRegisterValidationErrors() {

        when(firstRegister.validate(bestilling)).thenReturn(Mono.just("Ugyldig fordel"));
        when(secondRegister.validate(bestilling)).thenReturn(Mono.just("Mangler beskrivelse"));

        StepVerifier.create(service.validate(bestilling))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(DollyFunctionalException.class)
                        .hasMessageContaining("Ugyldig fordel")
                        .hasMessageContaining("Mangler beskrivelse"))
                .verify();
    }

    @Test
    void shouldPropagateValidationEndpointFailures() {

        var failure = new IllegalStateException("Inntektstub er utilgjengelig");
        when(firstRegister.validate(bestilling)).thenReturn(Mono.error(failure));

        StepVerifier.create(service.validate(bestilling))
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(failure))
                .verify();
    }
}
