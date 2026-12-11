package no.nav.dolly.bestilling.arbeidssoekerregisteret.mapper;

import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.arbeidssoekerregisteret.dto.ArbeidssoekerregisteretRequest;
import no.nav.dolly.mapper.MappingStrategy;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.arbeidssoekerregistrering.RsArbeidssoekerregisteret;
import org.springframework.stereotype.Component;

import static java.util.Objects.nonNull;

@Component
public class ArbeidssoekerregisteretMappingStrategy implements MappingStrategy {

    @Override
    public void register(MapperFactory factory) {
        factory.classMap(RsArbeidssoekerregisteret.class, ArbeidssoekerregisteretRequest.class)
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(RsArbeidssoekerregisteret rsArbeidssokerregisteret, ArbeidssoekerregisteretRequest request, MappingContext context) {

                        var ident = (String) context.getProperty("ident");
                        request.setIdentitetsnummer(ident);
                        if (nonNull(request.getJobbsituasjonsdetaljer())) {
                            request.getJobbsituasjonsdetaljer().setGjelderFraDato(null);
                            request.getJobbsituasjonsdetaljer().setGjelderTilDato(null);
                            request.getJobbsituasjonsdetaljer().setSisteArbeidsdag(null);
                            request.getJobbsituasjonsdetaljer().setSisteDagMedLoenn(null);
                            request.getJobbsituasjonsdetaljer().setStillingsprosent(null);
                        }
                    }
                })
                .byDefault()
                .register();
    }
}
