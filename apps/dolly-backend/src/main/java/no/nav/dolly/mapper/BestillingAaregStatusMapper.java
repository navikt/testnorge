package no.nav.dolly.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.dolly.domain.resultset.BAFeilkoder;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsStatusRapport;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.Collections.singletonList;
import static no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper.AAREG;
import static no.nav.dolly.mapper.StatusMiljoeIdentForholdUtility.checkAndUpdateStatus;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@Slf4j
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BestillingAaregStatusMapper {

    public static List<RsStatusRapport> buildAaregStatusMap(List<BestillingProgress> progressList) {
        //  status     miljø       ident
        Map<String, Map<String, Set<String>>> errorEnvIdents = new HashMap<>();

        progressList.forEach(progress -> {
            if (isNotBlank(progress.getAaregStatus())) {
                List.of(progress.getAaregStatus().split(",")).forEach(status -> {
                    var environErrMsg = status.split(":");
                    var environ = environErrMsg[0];
                    if (environErrMsg.length > 1 && isNotBlank(environErrMsg[1]) && isNotBlank(progress.getIdent())) {
                        var errMsg = environErrMsg[1].trim();
                        var errMsgWithBAFeilmelding = errMsg.contains("BA")
                                ? konverterBAfeilkodeTilFeilmelding(errMsg)
                                : errMsg;
                        checkAndUpdateStatus(errorEnvIdents, progress.getIdent(), environ, errMsgWithBAFeilmelding);
                    }
                });
            }
        });

        var statuser = errorEnvIdents.entrySet().stream().map(status ->
                        RsStatusRapport.Status.builder()
                                .melding(status.getKey().replace(";", ","))
                                .detaljert(status.getValue().entrySet().stream().map(miljo ->
                                                RsStatusRapport.Detaljert.builder()
                                                        .miljo(miljo.getKey())
                                                        .identer(miljo.getValue())
                                                        .build())
                                        .toList())
                                .build())
                .toList();

        return statuser.isEmpty() ? Collections.emptyList() :
                singletonList(RsStatusRapport.builder()
                        .navn(AAREG.getBeskrivelse())
                        .id(AAREG)
                        .statuser(statuser)
                        .build());
    }

    public static String konverterBAfeilkodeTilFeilmelding(String baKode) {
        var baFeilkode = getBaFeilkodeFromFeilmelding(baKode);
        try {
            return baKode.replace(baFeilkode, BAFeilkoder.valueOf(baFeilkode).getBeskrivelse());
        } catch (IllegalArgumentException _) {
            log.warn("Mottok ukjent BA feilkode i feilmeldingen: {}", baKode);
            return baKode;
        }
    }

    private static String getBaFeilkodeFromFeilmelding(String baKode) {
        var setninger = baKode.split(" ");
        return Arrays.stream(setninger)
                .filter(ord -> ord.contains("BA"))
                .findFirst()
                .orElse("");
    }
}