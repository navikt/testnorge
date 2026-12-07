package no.nav.dolly.service;

import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.AarsakTilInnsendingType;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.AarsakTilUtsettelseType;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.AarsakVedEndringType;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.BegrunnelseForReduksjonEllerIkkeUtbetaltType;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.NaturalytelseType;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.YtelseType;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.stream.Stream;

@Service
public class InntektsmeldingEnumService {

    public Mono<List<String>> getEnumType(EnumTypes enumType) {

        return Mono.just(switch (enumType) {
            case AARSAK_TIL_INNSENDING_TYPE -> (Stream.of(AarsakTilInnsendingType.values()))
                    .map(Enum::name)
                    .toList();
            case AARSAK_TIL_UTSETTELSE_TYPE -> Stream.of(AarsakTilUtsettelseType.values())
                    .map(Enum::name)
                    .toList();
            case AARSAK_VED_ENDRING_TYPE -> Stream.of(AarsakVedEndringType.values())
                    .map(Enum::name)
                    .toList();
            case BEGRUNNELSE_TYPE -> Stream.of(BegrunnelseForReduksjonEllerIkkeUtbetaltType.values())
                    .map(Enum::name)
                    .toList();
            case NATURALYTELSE_TYPE -> Stream.of(NaturalytelseType.values())
                    .map(Enum::name)
                    .toList();
            case YTELSE_TYPE -> Stream.of(YtelseType.values())
                    .map(Enum::name)
                    .toList();
        });
    }

    public enum EnumTypes {

        AARSAK_TIL_INNSENDING_TYPE,
        AARSAK_TIL_UTSETTELSE_TYPE,
        AARSAK_VED_ENDRING_TYPE,
        BEGRUNNELSE_TYPE,
        NATURALYTELSE_TYPE,
        YTELSE_TYPE
    }
}
