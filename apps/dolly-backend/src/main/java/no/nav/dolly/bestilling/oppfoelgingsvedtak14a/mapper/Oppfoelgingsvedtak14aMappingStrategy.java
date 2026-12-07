package no.nav.dolly.bestilling.oppfoelgingsvedtak14a.mapper;

import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.oppfoelgingsvedtak14a.dto.Oppfoelgingsvedtak14aRequestDTO;
import no.nav.dolly.mapper.MappingStrategy;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.oppfoelgingsvedtak14a.RsOppfoelgingsvedtak14aDTO;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.ZoneId;
import java.util.Random;

import static java.time.LocalDateTime.now;
import static java.util.Objects.isNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Component
public class Oppfoelgingsvedtak14aMappingStrategy implements MappingStrategy {

    private static final Random ansatt = new SecureRandom();

    @Override
    public void register(MapperFactory factory) {
        factory.classMap(RsOppfoelgingsvedtak14aDTO.class, Oppfoelgingsvedtak14aRequestDTO.class)
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(RsOppfoelgingsvedtak14aDTO kilde, Oppfoelgingsvedtak14aRequestDTO destinasjon, MappingContext context) {

                        destinasjon.setFnr((String) context.getProperty("ident"));
                        destinasjon.setOppfolgingsEnhet((String) context.getProperty("norgEnhet"));

                        if (isBlank(destinasjon.getVeilederIdent())) {
                            destinasjon.setVeilederIdent(getRandomAnsatt());
                        }

                        if (isNull(destinasjon.getVedtakFattet())) {
                            destinasjon.setVedtakFattet(now(ZoneId.of("Europe/Oslo")));
                        }

                        if (isBlank(destinasjon.getBegrunnelse())) {
                            destinasjon.setBegrunnelse("Automatisk opprettet av Dolly");
                        }
                    }
                })
                .exclude("oppfolgingsEnhet")
                .byDefault()
                .register();
    }

    public static String getRandomAnsatt() {

        return String.format("Z9%05d", ansatt.nextInt(99999));
    }
}
