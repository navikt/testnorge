package no.nav.dolly.mapper.strategy;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.domain.jpa.BestillingMal;
import no.nav.dolly.domain.resultset.entity.bestilling.RsMalBestillingUtenFavoritter;
import no.nav.testnav.libs.dto.dollybackend.v1.bestilling.RsBrukerUtenFavoritter;
import no.nav.dolly.mapper.MappingStrategy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class MalBestillingUtenFavoritterMappingStrategy implements MappingStrategy {

    private final JsonMapper jsonMapper;

    @Override
    public void register(MapperFactory factory) {
        factory.classMap(BestillingMal.class, RsMalBestillingUtenFavoritter.class)
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(BestillingMal kilde, RsMalBestillingUtenFavoritter destinasjon, MappingContext context) {

                        try {
                            destinasjon.setId(kilde.getId());
                            destinasjon.setMiljoer(kilde.getMiljoer());
                            destinasjon.setMalNavn(kilde.getMalNavn());
                            destinasjon.setBestilling(jsonMapper.readTree(kilde.getBestKriterier()));
                            destinasjon.setBruker(mapperFacade.map(kilde.getBruker(), RsBrukerUtenFavoritter.class));
                            destinasjon.setSistOppdatert(kilde.getSistOppdatert());

                        } catch (JacksonException e) {
                            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, e.getOriginalMessage());
                        }
                    }
                })
                .register();
    }
}
