package no.nav.dolly.bestilling.instdata.mapper;

import lombok.Getter;
import ma.glasnost.orika.CustomMapper;
import ma.glasnost.orika.MapperFactory;
import ma.glasnost.orika.MappingContext;
import no.nav.dolly.bestilling.instdata.domain.InstdataDTO;
import no.nav.dolly.mapper.MappingStrategy;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inst.RsInstdata;
import org.springframework.stereotype.Component;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Component
public class InstdataMappingStrategy implements MappingStrategy {

    @Override
    public void register(MapperFactory factory) {
        factory.classMap(RsInstdata.class, InstdataDTO.class)
                .customize(new CustomMapper<>() {
                    @Override
                    public void mapAtoB(RsInstdata rsInstdata, InstdataDTO instdata, MappingContext context) {

                        instdata.setNorskident((String) context.getProperty("ident"));
                        instdata.setRegistrertAv("Dolly");

                        var institusjonstype = mapKategori(rsInstdata.getInstitusjonstype());
                        instdata.setOppholdstype(nonNull(institusjonstype) ? institusjonstype.name() : null);
                        instdata.setInstitusjonsnummer(mapInstitusjonsnummer(rsInstdata.getInstitusjonstype()));
                        instdata.setTssEksternId(mapTssEksternId(rsInstdata.getInstitusjonstype()));
                    }

                    private static InstdataOppholdstype mapKategori(RsInstdata.InstdataInstitusjonstype type) {

                        if (isNull(type)) {
                            return null;
                        }
                        return switch (type) {
                            case AS -> InstdataOppholdstype.A;
                            case FO -> InstdataOppholdstype.S;
                            default -> InstdataOppholdstype.R;
                        };
                    }

                    private static String mapInstitusjonsnummer(RsInstdata.InstdataInstitusjonstype type) {

                        if (isNull(type)) {
                            return null;
                        }
                        return switch (type) {
                            case AS -> Institusjonsnummer.ADAMSTUEN_SYKEHJEM.getId();
                            case FO -> Institusjonsnummer.INDRE_OSTFOLD_FENGSEL.getId();
                            default -> Institusjonsnummer.HELGELANDSSYKEHUSET_HF.getId();
                        };
                    }

                    private static String mapTssEksternId(RsInstdata.InstdataInstitusjonstype type) {

                        if (isNull(type)) {
                            return null;
                        }
                        return switch (type) {
                            case AS -> TssEksternId.ADAMSTUEN_SYKEHJEM.getId();
                            case FO -> TssEksternId.INDRE_OSTFOLD_FENGSEL.getId();
                            default -> TssEksternId.HELGELANDSSYKEHUSET_HF.getId();
                        };
                    }
                })
                .byDefault()
                .register();
    }

    @Getter
    public enum InstdataOppholdstype {

        A ("Alders- og sykehjem"),
        D ("Dagpasient"),
        F ("Ferieopphold"),
        H ("Heldøgnpasient"),
        P ("Fødsel"),
        R ("Opptreningsinstitusjon"),
        S ("Soningsfange"),
        V ("Varetektsfange");

        private final String beskrivelse;

        InstdataOppholdstype(String beskrivelse) {
            this.beskrivelse = beskrivelse;
        }
    }

    @Getter
    public enum Institusjonsnummer {

        ADAMSTUEN_SYKEHJEM("1877666"),
        INDRE_OSTFOLD_FENGSEL("9700072"),
        HELGELANDSSYKEHUSET_HF("1879731");

        Institusjonsnummer(String id) {
            this.id = id;
        }

        private final String id;
    }

    @Getter
    public enum TssEksternId {

        ADAMSTUEN_SYKEHJEM("80000464106"),
        INDRE_OSTFOLD_FENGSEL("80000465653"),
        HELGELANDSSYKEHUSET_HF("80000464241");

        TssEksternId(String id) {
            this.id = id;
        }

        private final String id;
    }
}