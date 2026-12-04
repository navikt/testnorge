package no.nav.dolly.mapper;

import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsStatusRapport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper.INNTK;
import static org.assertj.core.api.Assertions.assertThat;

class BestillingInntektstubStatusMapperTest {

    @Test
    void shouldReturnNoReportsWhenNoProgressExists() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(List.of());

        assertThat(reports).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", ",, ,"})
    void shouldIgnoreBlankStatuses(String status) {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(
                List.of(progress("IDENT_1", status)));

        assertThat(reports).isEmpty();
    }

    @Test
    void shouldReturnReportForValidStatusAlongsideBlankStatuses() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(List.of(
                progress("IDENT_1", null),
                progress("IDENT_2", ""),
                progress("IDENT_3", ",, ,"),
                progress("IDENT_4", "Import: OK")));

        assertThat(reports).hasSize(1);
        assertThat(reports.getFirst().getId()).isEqualTo(INNTK);
        assertThat(reports.getFirst().getNavn()).isEqualTo(INNTK.getBeskrivelse());
        assertThat(reports.getFirst().getStatuser()).hasSize(1);
        assertThat(reports.getFirst().getStatuser().getFirst().getMelding()).isEqualTo("OK");
        assertThat(reports.getFirst().getStatuser().getFirst().getIdenter()).containsExactly("IDENT_4");
    }

    @Test
    void shouldGroupErrorsByTypeAndStatusWhenStatusesAreMixed() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(List.of(
                progress("IDENT_1", "Import: OK,Import: OK,Oppretting: Feil= Lagring feilet"),
                progress("IDENT_2", "Import: OK,Oppretting: Feil= Lagring feilet"),
                progress("IDENT_3", "Import: Henting feilet")));

        var statuses = reports.getFirst().getStatuser();
        assertThat(statuses).hasSize(2);
        assertThat(findStatus(statuses, "Feil: Oppretting: Lagring feilet").getIdenter())
                .containsExactlyInAnyOrder("IDENT_1", "IDENT_2");
        assertThat(findStatus(statuses, "Feil: Import: Henting feilet").getIdenter())
                .containsExactly("IDENT_3");
    }

    @Test
    void shouldIncludeOnlyIdentifiersSuccessfulForEveryType() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(List.of(
                progress("IDENT_1", "Import: OK"),
                progress("IDENT_1", ",Oppretting: OK"),
                progress("IDENT_2", "Import: Feil= Import feilet"),
                progress("IDENT_2", ",Oppretting: OK")));

        var statuses = reports.getFirst().getStatuser();
        assertThat(findStatus(statuses, "OK").getIdenter()).containsExactly("IDENT_1");
        assertThat(findStatus(statuses, "Feil: Import: Import feilet").getIdenter())
                .containsExactly("IDENT_2");
    }

    @Test
    void shouldDecodeErrorMessagesAndIgnoreEmptyEntries() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(List.of(
                progress("IDENT_1", ",Oppretting:  ugyldig= verdi; feil&detalj  ,, ")));

        var statuses = reports.getFirst().getStatuser();
        assertThat(statuses).hasSize(1);
        assertThat(statuses.getFirst().getMelding()).isEqualTo("Feil: Oppretting: ugyldig: verdi, feil,detalj");
        assertThat(statuses.getFirst().getIdenter()).containsExactly("IDENT_1");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Feil= Lagring feilet", "Oppretting: Feil= Lagring feilet"})
    void shouldMapLegacyAndTypedCreationErrors(String status) {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(
                List.of(progress("IDENT_1", status)));

        assertThat(reports.getFirst().getStatuser()).hasSize(1);
        assertThat(reports.getFirst().getStatuser().getFirst().getMelding()).isEqualTo("Feil: Oppretting: Lagring feilet");
        assertThat(reports.getFirst().getStatuser().getFirst().getIdenter()).containsExactly("IDENT_1");
    }

    @Test
    void shouldMapLegacySuccessStatus() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(
                List.of(progress("IDENT_1", "OK")));

        assertThat(reports.getFirst().getStatuser()).hasSize(1);
        assertThat(reports.getFirst().getStatuser().getFirst().getMelding()).isEqualTo("OK");
        assertThat(reports.getFirst().getStatuser().getFirst().getIdenter()).containsExactly("IDENT_1");
    }

    @Test
    void shouldGroupEachCreationErrorWithAllAffectedIdentifiers() {

        var reports = BestillingInntektstubStatusMapper.buildInntektstubStatusMap(List.of(
                progress("IDENT_1", ",Oppretting: Feil= First= error; details,Oppretting: Feil= Second error"),
                progress("IDENT_2", "Oppretting: Feil= Second error")));

        var statuses = reports.getFirst().getStatuser();
        assertThat(statuses).hasSize(2);
        assertThat(findStatus(statuses, "Feil: Oppretting: First: error, details").getIdenter())
                .containsExactly("IDENT_1");
        assertThat(findStatus(statuses, "Feil: Oppretting: Second error").getIdenter())
                .containsExactlyInAnyOrder("IDENT_1", "IDENT_2");
    }

    private static BestillingProgress progress(String ident, String status) {

        return BestillingProgress.builder()
                .ident(ident)
                .inntektstubStatus(status)
                .build();
    }

    private static RsStatusRapport.Status findStatus(List<RsStatusRapport.Status> statuses, String message) {

        return statuses.stream()
                .filter(status -> message.equals(status.getMelding()))
                .findFirst()
                .orElseThrow();
    }
}
