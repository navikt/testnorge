package no.nav.testnav.apps.templatesearchservice.config;

import no.nav.testnav.apps.templatesearchservice.domain.SoekType;
import org.springframework.core.convert.converter.Converter;

import java.util.Locale;

public class SoekTypeConverter implements Converter<String, SoekType> {

    @Override
    public SoekType convert(String source) {
        return SoekType.valueOf(source.trim().toUpperCase(Locale.ROOT));
    }
}
