package no.nav.dolly.mapper;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import no.nav.dolly.domain.jpa.BestillingProgress;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsStatusRapport;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;
import static no.nav.testnav.libs.dto.dollybackend.v1.systemtype.SystemTyper.OPPFOELGINGSVEDTAK14A;
import static no.nav.dolly.mapper.StatusMiljoeIdentForholdUtility.decodeMsg;
import static no.nav.dolly.util.ListUtil.listOf;
import static org.apache.commons.lang3.StringUtils.isNotBlank;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BestillingOppfoelgingsvedtak14aStatusMapper {

    public static List<RsStatusRapport> buildOppfoelgingsvedtak14aStatusMap(List<BestillingProgress> progressList) {

        Map<String, List<String>> statusMap = new HashMap<>();

        progressList.forEach(progress -> {
            if (isNotBlank(progress.getOppfoelgingsvedtak14aStatus())) {
                if (statusMap.containsKey(progress.getOppfoelgingsvedtak14aStatus())) {
                    statusMap.get(progress.getOppfoelgingsvedtak14aStatus()).add(progress.getIdent());
                } else {
                    statusMap.put(progress.getOppfoelgingsvedtak14aStatus(), listOf(progress.getIdent()));
                }
            }
        });

        return statusMap.isEmpty() ? emptyList() :
                singletonList(RsStatusRapport.builder().id(OPPFOELGINGSVEDTAK14A).navn(OPPFOELGINGSVEDTAK14A.getBeskrivelse())
                        .statuser(statusMap.entrySet().stream().map(entry -> RsStatusRapport.Status.builder()
                                        .melding(decodeMsg(entry.getKey()))
                                        .identer(entry.getValue())
                                        .build())
                                .toList())
                        .build());
    }
}