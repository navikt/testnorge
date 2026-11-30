package no.nav.testnav.libs.dto.dollybackend.v1.registre.tpsmessagingservice;

import no.nav.testnav.libs.dto.kontoregister.v1.BankkontonrNorskDTO;

import java.util.List;

public record NorskBankkontoRequest(String ident,
                                    List<String> miljoer,
                                    BankkontonrNorskDTO body
) {
}
