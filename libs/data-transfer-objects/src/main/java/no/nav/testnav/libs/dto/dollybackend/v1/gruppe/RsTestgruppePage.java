package no.nav.testnav.libs.dto.dollybackend.v1.gruppe;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RsTestgruppePage {

    private Integer antallPages;
    private Integer pageNo;
    private Integer pageSize;
    private Long antallElementer;
    private List<RsTestgruppe> contents;
    private List<RsTestgruppe> favoritter;
}
