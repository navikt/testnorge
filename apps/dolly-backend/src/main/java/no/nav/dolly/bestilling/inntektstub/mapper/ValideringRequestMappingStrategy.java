package no.nav.dolly.bestilling.inntektstub.mapper;

import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.inntektstub.domain.ValideringRequest;
import no.nav.dolly.exceptions.DollyFunctionalException;
import no.nav.dolly.mapper.MappingStrategy;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsInntekt;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektstub.RsTilleggsinformasjon;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Function;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Component
public class ValideringRequestMappingStrategy implements MappingStrategy {

    private static final Map<String, Function<RsTilleggsinformasjon, Object>> TILLEGGSINFORMASJONSTYPER = Map.ofEntries(
            Map.entry("BilOgBaat", RsTilleggsinformasjon::getBilOgBaat),
            Map.entry("BonusFraForsvaret", RsTilleggsinformasjon::getBonusFraForsvaret),
            Map.entry("DagmammaIEgenBolig", RsTilleggsinformasjon::getDagmammaIEgenBolig),
            Map.entry("Periode", RsTilleggsinformasjon::getEtterbetalingsperiode),
            Map.entry("NorskKontinentalsokkel", RsTilleggsinformasjon::getInntektPaaNorskKontinentalsokkel),
            Map.entry("Livrente", RsTilleggsinformasjon::getLivrente),
            Map.entry("LottOgPartInnenFiske", RsTilleggsinformasjon::getLottOgPart),
            Map.entry("Nettoloennsordning", RsTilleggsinformasjon::getNettoloenn),
            Map.entry("AldersUfoereEtterlatteAvtalefestetOgKrigspensjon", RsTilleggsinformasjon::getPensjon),
            Map.entry("ReiseKostOgLosji", RsTilleggsinformasjon::getReiseKostOgLosji),
            Map.entry("SpesielleInntjeningsforhold", RsTilleggsinformasjon::getInntjeningsforhold),
            Map.entry("UtenlandskArtist", RsTilleggsinformasjon::getUtenlandskArtist));

    @Override
    public void register(MapperFactory factory) {
        factory.classMap(RsInntekt.class, ValideringRequest.class)
                .field("tilleggsinformasjon.bonusFraForsvaret.aaretUtbetalingenGjelderFor", "aaretUtbetalingenGjelderFor")
                .field("tilleggsinformasjon.inntjeningsforhold.inntjeningsforhold", "inntjeningsforhold")
                .field("tilleggsinformasjon.reiseKostOgLosji.persontype", "persontype")
                .field("tilleggsinformasjon.pensjon.grunnpensjonsbeloep", "grunnpensjonsbeloep")
                .field("tilleggsinformasjon.pensjon.tilleggspensjonsbeloep", "tilleggspensjonsbeloep")
                .field("tilleggsinformasjon.pensjon.ufoeregrad", "ufoeregrad")
                .field("tilleggsinformasjon.pensjon.pensjonsgrad", "pensjonsgrad")
                .field("tilleggsinformasjon.pensjon.heravEtterlattepensjon", "heravEtterlattepensjon")
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(RsInntekt source, ValideringRequest target, MappingContext context) {
                        target.setMaaned(context.getProperty("periode").toString());
                        mapTilleggsinformasjon(source.getTilleggsinformasjon(), target);
                    }
                })
                .byDefault()
                .register();
    }

    private void mapTilleggsinformasjon(RsTilleggsinformasjon source, ValideringRequest target) {
        if (isNull(source)) {
            return;
        }

        var typer = TILLEGGSINFORMASJONSTYPER.entrySet().stream()
                .filter(entry -> nonNull(entry.getValue().apply(source)))
                .map(Map.Entry::getKey)
                .toList();
        if (typer.size() > 1) {
            throw new DollyFunctionalException("Inntekten kan bare ha én type tilleggsinformasjon.");
        }
        if (!typer.isEmpty()) {
            target.setTilleggsinformasjonstype(typer.getFirst());
        }

        if (nonNull(source.getEtterbetalingsperiode())) {
            target.setEtterbetalingsperiodeStart(dato(source.getEtterbetalingsperiode().getStartdato()));
            target.setEtterbetalingsperiodeSlutt(dato(source.getEtterbetalingsperiode().getSluttdato()));
        }
        if (nonNull(source.getPensjon()) && nonNull(source.getPensjon().getTidsrom())) {
            target.setPensjonTidsromStart(dato(source.getPensjon().getTidsrom().getStartdato()));
            target.setPensjonTidsromSlutt(dato(source.getPensjon().getTidsrom().getSluttdato()));
        }
    }

    private String dato(LocalDateTime dato) {
        return isNull(dato) ? null : dato.toLocalDate().toString();
    }
}
