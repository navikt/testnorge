package no.nav.dolly.bestilling.pensjonforvalter.mapper;

import lombok.val;
import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.pensjonforvalter.domain.PensjonPoppGenerertInntektRequest;
import no.nav.dolly.bestilling.pensjonforvalter.domain.PensjonPoppGenerertInntektRequest.PoppGenerertInntektRequest;
import no.nav.dolly.mapper.MappingStrategy;
import org.springframework.stereotype.Component;

import java.util.List;

import static no.nav.dolly.bestilling.pensjonforvalter.utils.PensjonforvalterUtils.IDENT;
import static no.nav.dolly.bestilling.pensjonforvalter.utils.PensjonforvalterUtils.MILJOE;
import static no.nav.testnav.libs.dto.dollybackend.v1.registre.pensjon.PensjonData.*;

@Component
public class PensjonGenerertInntektMappingStrategy implements MappingStrategy {

    @Override
    public void register(MapperFactory factory) {

        factory.classMap(PoppGenerertInntektWrapper.class, PensjonPoppGenerertInntektRequest.class)
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(PoppGenerertInntektWrapper generertInntektWrapper, PensjonPoppGenerertInntektRequest request, MappingContext context) {

                        val ident = (String) context.getProperty(IDENT);
                        val miljoe = (String) context.getProperty(MILJOE);

                        request.setFnr(ident);
                        request.setMiljoer(List.of(miljoe));
                    }
                })
                .byDefault()
                .register();

        factory.classMap(PoppGenerertInntekt.class, PoppGenerertInntektRequest.class)
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(PoppGenerertInntekt generertInntekt, PoppGenerertInntektRequest request, MappingContext context) {

                        request.setAar(generertInntekt.getAr());
                    }
                })
                .byDefault()
                .register();
    }
}