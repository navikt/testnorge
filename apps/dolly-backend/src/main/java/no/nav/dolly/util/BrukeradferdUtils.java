package no.nav.dolly.util;

import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyBestilling;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.InvocationTargetException;
import java.time.DateTimeException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import static java.util.Collections.emptyMap;
import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.BooleanUtils.isTrue;

@Slf4j
@UtilityClass
public class BrukeradferdUtils {

    private static final String NO_DATA = "Uspesifisert";
    private static final Set<String> EXCLUDE_METHODS = Set.of("getClass", "getMalBestillingNavn", "getEnvironments", "getId");

    public record AkkumulertKriterium(String fagsystem, Integer antall, Map<String, Object> detaljer) {
    }

    private record Kriteriumsrad(String fagsystem, Integer antall, Map<String, String> detaljer) {
    }

    public static <T> List<AkkumulertKriterium> getAkkumulerteKriterier(
            List<T> kriterier,
            Function<T, String> bestKriterierExtractor,
            ToIntFunction<T> antallExtractor,
            JsonMapper jsonMapper) {

        return kriterier.stream()
                .map(kriterium -> {
                    var bestKriterier = bestKriterierExtractor.apply(kriterium);
                    var antall = antallExtractor.applyAsInt(kriterium);
                    return StringUtils.isBlank(bestKriterier)
                            ? Map.of(NO_DATA, antall)
                            : getAntallAdferd(bestKriterier, antall, jsonMapper);
                })
                .flatMap(map -> map.entrySet().stream())
                .map(entry -> new Kriteriumsrad(
                        entry.getKey().split("=")[0],
                        entry.getValue(),
                        entry.getKey().split("=").length > 1 ?
                                Arrays.stream(entry.getKey().split("=")[1].split(","))
                                        .filter(StringUtils::isNotBlank)
                                        .collect(Collectors.toMap(s -> s.split(":")[0], s -> s.split(":")[1]))
                                : Map.of()))
                .collect(Collectors.groupingBy(Kriteriumsrad::fagsystem))
                .entrySet().stream()
                .map(entry -> new AkkumulertKriterium(
                        entry.getKey(),
                        entry.getValue().stream().mapToInt(Kriteriumsrad::antall).sum(),
                        slaSammenDetaljer(entry.getValue())))
                .toList();
    }

    private static Map<String, Integer> getAntallAdferd(String bestKriterier, Integer antall, JsonMapper jsonMapper) {

        try {
            return getAntallAdferd(jsonMapper.readValue(bestKriterier, RsDollyBestilling.class), antall);
        } catch (JacksonException | DateTimeException e) {
            log.warn("Kunne ikke lese bestillingskriterier for brukeradferd, teller bestillingen som {}: {}",
                    NO_DATA, e.getClass().getSimpleName());
            return Map.of(NO_DATA, antall);
        }
    }

    private static Map<String, Object> slaSammenDetaljer(List<Kriteriumsrad> rader) {

        var kategoriskeDetaljer = new HashMap<String, Integer>();
        var antallsdetaljer = new HashMap<String, Integer>();

        rader.forEach(rad -> rad.detaljer().forEach((key, value) -> {
            try {
                antallsdetaljer.merge(key, Integer.parseInt(value) * rad.antall(), Integer::sum);
            } catch (NumberFormatException _) {
                kategoriskeDetaljer.merge("%s-%s".formatted(key, value), rad.antall(), Integer::sum);
            }
        }));

        if (kategoriskeDetaljer.isEmpty() && antallsdetaljer.isEmpty()) {
            return emptyMap();
        }

        var detaljer = new HashMap<String, Object>(kategoriskeDetaljer);
        detaljer.putAll(antallsdetaljer);
        return detaljer;
    }

    public static Map<String, Integer> getAntallAdferd(RsDollyBestilling bestilling, Integer antall) {

        var adferd = new HashMap<String, Integer>();
        Arrays.stream(bestilling.getClass().getMethods())
                .filter(metode -> metode.getName().startsWith("get"))
                .filter(metode -> !EXCLUDE_METHODS.contains(metode.getName()))
                .forEach(metode -> {
                    var system = metode.getName().substring(3);
                    try {

                        var verdi = metode.invoke(bestilling);

                        if (metode.getReturnType().equals(List.class) && !((List) verdi).isEmpty()
                            || !metode.getReturnType().equals(List.class) && nonNull(verdi)) {

                            adferd.merge(decodeData(system, bestilling), antall, Integer::sum);
                        }

                    } catch (IllegalAccessException | InvocationTargetException e) {
                        log.error("Feil ved henting av adferd: {}", e.getMessage(), e);
                        throw new RuntimeException(e);
                    }
                });
        if (adferd.isEmpty()) {
            adferd.put(NO_DATA, antall);
        }
        return adferd;
    }

    private static  String decodeData(String system, RsDollyBestilling bestilling) {

        return switch (system) {
            case "Pdldata" -> decodePdl(bestilling);
            case "Pensjonforvalter" -> decodePensjon(bestilling);
            case "Arenaforvalter" -> decodeArena(bestilling);
            case "Aareg" -> decodeAareg(bestilling);
            case "Fullmakt", "Instdata", "Inntekter", "SigrunstubPensjonsgivende",
                 "SigrunstubSummertSkattegrunnlag", "Dokarkiv",
                 "Yrkesskader","EtterlatteYtelser" -> decodeAntall(bestilling, system);
            case "Bankkonto" -> decodeBankkonto(bestilling);
            default -> system;
        };
    }

    private static String decodeBankkonto(RsDollyBestilling bestilling) {

        var builder = new StringBuilder("Bankkonto=");

        var bankkonto = bestilling.getBankkonto();
        if (nonNull(bankkonto)) {
            if (nonNull(bankkonto.getNorskBankkonto())) {
                builder.append(",NorskBankkonto:true");
            }
            if (nonNull(bankkonto.getUtenlandskBankkonto())){
                builder.append(",UtenlandskBankkonto:true");
            }
        }

        return builder.toString();
    }

    private static String decodeAntall(RsDollyBestilling bestilling, String system) {

        var builder = new StringBuilder("%s=".formatted(system));

        try {
            var register = (List) bestilling.getClass().getMethod("get%s".formatted(system))
                    .invoke(bestilling);

            builder.append(",Array-størrelse/antall:")
                    .append(register.size());
        } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException e) {
            log.error("Feil ved henting av antall: {}", e.getMessage(), e);
            throw new RuntimeException(e);
        }

        return builder.toString();
    }

    private static String decodeAareg(RsDollyBestilling bestilling) {

        var builder = new StringBuilder("Aareg=");

        var aaregdata = bestilling.getAareg();
        builder.append(",Antall arbeidsforhold:")
                .append(aaregdata.size());

        return builder.toString();
    }

    private static String decodeArena(RsDollyBestilling bestilling) {

        var builder = new StringBuilder("Arena=");

        var arenadata = bestilling.getArenaforvalter();
        if (nonNull(arenadata)) {
            if (!arenadata.getAap().isEmpty()) {
                builder.append(",AAP:true");
            }
            if (!arenadata.getAap115().isEmpty()) {
                builder.append(",AAP115:true");
            }
            if (!arenadata.getDagpenger().isEmpty()) {
                builder.append(",Dagpenger:true");
            }
            if (nonNull(arenadata.getArenaBrukertype())) {
                builder.append(",ArenaBrukertype:")
                        .append(arenadata.getArenaBrukertype());
            }
            if (nonNull(arenadata.getKvalifiseringsgruppe())) {
                builder.append(",Kvalifiseringsgruppe:")
                        .append(arenadata.getKvalifiseringsgruppe());
            }
        }
        return builder.toString();
    }

    private static String decodePensjon(RsDollyBestilling bestilling) {

        var builder = new StringBuilder("Pensjon=");

        var pensjonsdata = bestilling.getPensjonforvalter();
        if (nonNull(pensjonsdata)) {
            if (nonNull(pensjonsdata.getInntekt())) {
                builder.append(",PoppInntekt:true");
            }
            if (nonNull(pensjonsdata.getGenerertInntekt())) {
                builder.append(",PoppSpesifisertInntekt:true");
            }
            if (nonNull(pensjonsdata.getAlderspensjon())) {
                builder.append(",Alderspensjon:true");
            }
            if (nonNull(pensjonsdata.getUforetrygd())) {
                builder.append(",Uforetrygd:true");
            }
            if (!pensjonsdata.getPensjonsavtale().isEmpty()) {
                builder.append(",Pensjonsavtale:")
                        .append(pensjonsdata.getPensjonsavtale().size());
            }
            if (!pensjonsdata.getTp().isEmpty()) {
                builder.append(",Tjenestepensjon:")
                        .append(pensjonsdata.getTp().size());
            }
            if (nonNull(pensjonsdata.getAfpOffentlig())) {
                builder.append(",AfpOffentlig:true");
            }
        }
        return builder.toString();
    }

    private static String decodePdl(RsDollyBestilling bestilling) {

        var builder = new StringBuilder("PdlData=");

        var pdldata = bestilling.getPdldata();
        if (nonNull(pdldata.getOpprettNyPerson())) {
            if (isTrue(pdldata.getOpprettNyPerson().getId2032())) {
                builder.append(",Id2032:true");
            } else {
                builder.append(",Syntetisk:")
                        .append(isTrue(pdldata.getOpprettNyPerson().getSyntetisk()));
            }
            if (nonNull(pdldata.getOpprettNyPerson().getAlder())) {
                builder.append(",Alder:true");
            }
            if (nonNull(pdldata.getOpprettNyPerson().getFoedtEtter())) {
                builder.append(",FødtEtter:true");
            }
            if (nonNull(pdldata.getOpprettNyPerson().getFoedtFoer())) {
                builder.append(",FødtFør:true");
            }
        } else {
            builder.append(",Legg-til/endre:true");
        }
        if (nonNull(pdldata.getPerson())) {
            Arrays.stream(pdldata.getPerson().getClass().getMethods())
                    .filter(metode -> metode.getName().startsWith("get"))
                    .filter(metode -> metode.getReturnType().equals(List.class))
                    .forEach(metode -> {
                        var opplysning = metode.getName().substring(3);
                        try {
                            var verdi = (List) metode.invoke(pdldata.getPerson());
                            if (!verdi.isEmpty()) {

                                builder.append(",")
                                        .append(opplysning)
                                        .append(':')
                                        .append(verdi.size());
                            }
                        } catch (IllegalAccessException | InvocationTargetException e) {
                            log.error("Feil ved henting av adferd: {}", e.getMessage(), e);
                            throw new RuntimeException(e);
                        }
                    });
        }
        return builder.toString();
    }
}
