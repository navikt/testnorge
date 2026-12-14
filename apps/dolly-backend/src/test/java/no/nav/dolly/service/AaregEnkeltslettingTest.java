package no.nav.dolly.service;

import no.nav.dolly.bestilling.aareg.AaregConsumer;
import no.nav.dolly.exceptions.DollyFunctionalException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AaregEnkeltslettingTest {

    @Mock
    private AaregConsumer aaregConsumer;

    @InjectMocks
    private AaregEnkeltsletting service;

    @Test
    void shouldDeleteOnlyInSelectedEnvironment() {
        when(aaregConsumer.slettArbeidsforhold("q2", 123L)).thenReturn(Mono.empty());

        StepVerifier.create(service.slett("q2", 123L)).verifyComplete();

        verify(aaregConsumer).slettArbeidsforhold("q2", 123L);
    }

    @Test
    void shouldRejectUnsupportedEnvironment() {
        StepVerifier.create(service.slett("q0", 123L)).verifyError(DollyFunctionalException.class);

        verifyNoInteractions(aaregConsumer);
    }

    @Test
    void shouldReportFailedDelete() {
        when(aaregConsumer.slettArbeidsforhold("q2", 123L))
                .thenReturn(Mono.error(new IllegalStateException("Feil fra tjenesten")));

        StepVerifier.create(service.slett("q2", 123L)).verifyError(DollyFunctionalException.class);
    }
}
