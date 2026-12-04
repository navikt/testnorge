package no.nav.testnav.libs.dto.dollybackend.v1.registre.tpsmessagingservice;

import no.nav.testnav.libs.dto.kontoregister.v1.BankkontonrUtlandDTO;

import java.util.List;

public record UtenlandskBankkontoRequest(String ident,
                                         List<String> miljoer,
                                         BankkontonrUtlandDTO body
) {
}
