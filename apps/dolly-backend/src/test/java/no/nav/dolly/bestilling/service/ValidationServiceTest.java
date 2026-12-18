package no.nav.dolly.bestilling.service;

import no.nav.dolly.bestilling.ValidationClientRegister;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ValidationServiceTest {

    private final ValidationClientRegister firstRegister = mock(ValidationClientRegister.class);
    private final ValidationClientRegister secondRegister = mock(ValidationClientRegister.class);
    private final ValidatorService service = new ValidatorService(List.of(firstRegister, secondRegister), JsonMapper.builder().build());
    private final RsDollyUtvidetBestilling bestilling = new RsDollyUtvidetBestilling();

    @Test
    void shouldCompleteWithoutValidationErrors() {

        when(firstRegister.valider(bestilling)).thenReturn(Mono.empty());
        when(secondRegister.valider(bestilling)).thenReturn(Mono.just(" "));

        StepVerifier.create(service.valider(bestilling)).verifyComplete();
    }

    @Test
    void shouldRejectBestillingWithAllRegisterValidationErrors() {

        when(firstRegister.valider(bestilling)).thenReturn(Mono.just("Ugyldig fordel"));
        when(secondRegister.valider(bestilling)).thenReturn(Mono.just("Mangler beskrivelse\n Mangler dato \n"));
        when(firstRegister.getBestillingsfelter()).thenReturn(Set.of("inntekt"));
        when(secondRegister.getBestillingsfelter()).thenReturn(Set.of("dokarkiv"));

        StepVerifier.create(service.valider(bestilling))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(DollyFunctionalException.class)
                        .hasMessage("{\"inntekt\":[\"Ugyldig fordel\"],\"dokarkiv\":[\"Mangler beskrivelse\",\"Mangler dato\"]}"))
                .verify();
    }

    @Test
    void shouldPropagateValidationEndpointFailures() {

        var failure = new IllegalStateException("Inntektstub er utilgjengelig");
        when(firstRegister.valider(bestilling)).thenReturn(Mono.error(failure));

        StepVerifier.create(service.valider(bestilling))
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(failure))
                .verify();
    }
}
