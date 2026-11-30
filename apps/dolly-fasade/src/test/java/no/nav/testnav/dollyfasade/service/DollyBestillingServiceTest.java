package no.nav.testnav.dollyfasade.service;

import no.nav.testnav.dollyfasade.consumers.DollyBackendConsumer;
import no.nav.testnav.dollyfasade.consumers.TenorSearchConsumer;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingFraIdenterRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestillingRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyImportFraPdlRequest;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBestillingStatus;
import no.nav.testnav.libs.dto.pdlforvalter.v1.AvailibilityResponseDTO;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.TenorOversiktResponse;
import no.nav.testnav.libs.dto.tenorsearchservice.v1.TenorRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DollyBestillingServiceTest {

    @Mock
    private DollyBackendConsumer dollyBackendConsumer;

    @Mock
    private IdentEksistensService identEksistensService;

    @Mock
    private TenorSearchConsumer tenorSearchConsumer;

    @InjectMocks
    private DollyBestillingService dollyBestillingService;

    @ParameterizedTest
    @CsvSource(value = {"null, 1", "-1, 1", "0, 1", "1, 1", "3, 3", "5, 5", "6, 5"}, nullValues = "null")
    void shouldNormalizeCountAndCreateSyntheticPersons(Integer antall, int expectedAntall) {
        var request = new RsDollyBestillingRequest();
        request.setAntall(antall);
        var status = new RsBestillingStatus();
        when(dollyBackendConsumer.bestillingFraKriterier(12008L, request)).thenReturn(Mono.just(status));

        assertThat(dollyBestillingService.bestillingFraKriterier(12008L, request).block()).isSameAs(status);

        assertThat(request.getAntall()).isEqualTo(expectedAntall);
        assertThat(request.getNavSyntetiskIdent()).isTrue();
        assertThat(request.getPdldata().getOpprettNyPerson().getSyntetisk()).isTrue();
        verify(dollyBackendConsumer).bestillingFraKriterier(12008L, request);
        verifyNoInteractions(identEksistensService, tenorSearchConsumer);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldRejectMissingOrEmptyIdentifiers(List<String> identer) {
        var request = new RsDollyBestillingFraIdenterRequest();
        request.setOpprettFraIdenter(identer);

        assertThatThrownBy(() -> dollyBestillingService.bestillingFraIdenter(12008L, request).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, exception -> {
                    assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.getReason()).isEqualTo("Ingen identer er angitt for bestilling");
                });

        verifyNoInteractions(identEksistensService, dollyBackendConsumer);
    }

    @Test
    void shouldRejectUnavailableIdentifiers() {
        var request = new RsDollyBestillingFraIdenterRequest();
        request.setOpprettFraIdenter(List.of("ident-1"));
        when(identEksistensService.getAvailSyntetisk(request.getOpprettFraIdenter()))
                .thenReturn(Flux.just(new AvailibilityResponseDTO("ident-1", "Ikke ledig", false)));

        assertThatThrownBy(() -> dollyBestillingService.bestillingFraIdenter(12008L, request).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldRejectEmptyAvailabilityResult() {
        var request = new RsDollyBestillingFraIdenterRequest();
        request.setOpprettFraIdenter(List.of("ident-1"));
        when(identEksistensService.getAvailSyntetisk(request.getOpprettFraIdenter()))
                .thenReturn(Flux.empty());

        assertThatThrownBy(() -> dollyBestillingService.bestillingFraIdenter(12008L, request).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldOrderAtMostFiveAvailableIdentifiers() {
        var request = new RsDollyBestillingFraIdenterRequest();
        var identer = List.of("ident-1", "ident-2", "ident-3", "ident-4", "ident-5", "ident-6", "ident-7");
        request.setOpprettFraIdenter(identer);
        var status = new RsBestillingStatus();
        when(identEksistensService.getAvailSyntetisk(identer))
                .thenReturn(Flux.fromIterable(identer)
                        .map(ident -> new AvailibilityResponseDTO(ident, null, !ident.equals("ident-1"))));
        when(dollyBackendConsumer.opprettFraIdenterBestilling(12008L, request)).thenReturn(Mono.just(status));

        assertThat(dollyBestillingService.bestillingFraIdenter(12008L, request).block()).isSameAs(status);

        assertThat(request.getOpprettFraIdenter())
                .containsExactly("ident-2", "ident-3", "ident-4", "ident-5", "ident-6");
        verify(dollyBackendConsumer).opprettFraIdenterBestilling(12008L, request);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldRejectMissingOrEmptyImportIdentifiers(List<String> identer) {
        var request = new RsDollyImportFraPdlRequest();
        request.setIdenter(identer);

        assertThatThrownBy(() -> dollyBestillingService.importFraPdlBestilling(12008L, request).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, exception -> {
                    assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.getReason()).isEqualTo("Ingen identer er angitt for bestilling");
                });

        verifyNoInteractions(tenorSearchConsumer, dollyBackendConsumer);
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"BAD_REQUEST", "SERVICE_UNAVAILABLE"})
    void shouldPropagateTenorErrorStatusAndReason(HttpStatus status) {
        var request = new RsDollyImportFraPdlRequest();
        request.setIdenter(List.of("ident-1"));
        when(tenorSearchConsumer.getTestdataOversikt(any(TenorRequest.class)))
                .thenReturn(Mono.just(TenorOversiktResponse.builder()
                        .status(status)
                        .error("Tenor error")
                        .build()));

        assertThatThrownBy(() -> dollyBestillingService.importFraPdlBestilling(12008L, request).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, exception -> {
                    assertThat(exception.getStatusCode()).isEqualTo(status);
                    assertThat(exception.getReason()).contains("Tenor error");
                });

        verifyNoInteractions(dollyBackendConsumer);
    }

    @ParameterizedTest
    @MethodSource("ineligibleTenorResponses")
    void shouldRejectImportWhenNoIdentifiersAreEligible(TenorOversiktResponse response) {
        var request = new RsDollyImportFraPdlRequest();
        request.setIdenter(List.of("ident-1"));
        when(tenorSearchConsumer.getTestdataOversikt(any(TenorRequest.class)))
                .thenReturn(Mono.just(response));

        assertThatThrownBy(() -> dollyBestillingService.importFraPdlBestilling(12008L, request).block())
                .isInstanceOfSatisfying(ResponseStatusException.class, exception ->
                        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verifyNoInteractions(dollyBackendConsumer);
    }

    @Test
    void shouldImportAtMostFiveEligibleIdentifiers() {
        var request = new RsDollyImportFraPdlRequest();
        request.setIdenter(List.of("ident-1", "ident-2", "ident-3", "ident-4", "ident-5", "ident-6", "ident-7"));
        var status = new RsBestillingStatus();
        when(tenorSearchConsumer.getTestdataOversikt(any(TenorRequest.class)))
                .thenAnswer(invocation -> {
                    TenorRequest tenorRequest = invocation.getArgument(0);
                    var ident = tenorRequest.getIdentifikator();
                    return Mono.just(tenorResponse(ident, 1, ident.equals("ident-1")));
                });
        when(dollyBackendConsumer.importFraPdlBestilling(12008L, request)).thenReturn(Mono.just(status));

        assertThat(dollyBestillingService.importFraPdlBestilling(12008L, request).block()).isSameAs(status);

        assertThat(request.getIdenter()).containsExactly("ident-2", "ident-3", "ident-4", "ident-5", "ident-6");
        verify(dollyBackendConsumer).importFraPdlBestilling(12008L, request);
    }

    private static Stream<TenorOversiktResponse> ineligibleTenorResponses() {
        return Stream.of(
                tenorResponse("ident-1", 0, false),
                tenorResponse("ident-1", 2, false),
                tenorResponse("ident-1", 1, true),
                tenorResponse("ident-1", 1, null),
                TenorOversiktResponse.builder()
                        .status(HttpStatus.OK)
                        .data(TenorOversiktResponse.Data.builder().treff(1).build())
                        .build());
    }

    private static TenorOversiktResponse tenorResponse(String ident, int treff, Boolean iBruk) {
        return TenorOversiktResponse.builder()
                .status(HttpStatus.OK)
                .data(TenorOversiktResponse.Data.builder()
                        .treff(treff)
                        .personer(List.of(TenorOversiktResponse.Person.builder()
                                .id(ident)
                                .iBruk(iBruk)
                                .build()))
                        .build())
                .build();
    }
}
