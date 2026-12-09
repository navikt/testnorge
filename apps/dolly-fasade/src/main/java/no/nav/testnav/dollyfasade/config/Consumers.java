package no.nav.testnav.dollyfasade.config;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.testnav.libs.securitycore.domain.ServerProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import static lombok.AccessLevel.PACKAGE;

@Configuration
@ConfigurationProperties(prefix = "consumers")
@NoArgsConstructor(access = PACKAGE)
@Getter
@Setter(PACKAGE)
public class Consumers {

    private ServerProperties dollyBackend;
    private ServerProperties dollySearchService;
    private ServerProperties identPool;
    private ServerProperties personService;
    private ServerProperties pdlForvalter;
    private ServerProperties tenorSearchService;
    private ServerProperties nomApi;
}