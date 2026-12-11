package no.nav.dolly.config;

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

    private ServerProperties altinn3TilgangService;
    private ServerProperties arbeidssoekerregisteretProxy;
    private ServerProperties brukerService;
    private ServerProperties etterlatte;
    private ServerProperties nomApi;
    private ServerProperties nomProxy;
    private ServerProperties safProxy;
    private ServerProperties teamkatalog;
    private ServerProperties testnavAaregProxy;
    private ServerProperties testnavArbeidsplassenCVProxy;
    private ServerProperties testnavArenaForvalterenProxy;
    private ServerProperties testnavDokarkivProxy;
    private ServerProperties testnavDollyProxy;
    private ServerProperties testnavInntektsmeldingService;
    private ServerProperties testnavKodeverkService;
    private ServerProperties testnavMedlProxy;
    private ServerProperties testnavMiljoerService;
    private ServerProperties testnavNorg2Proxy;
    private ServerProperties testnavOrganisasjonForvalter;
    private ServerProperties testnavOrganisasjonService;
    private ServerProperties testnavPdlForvalter;
    private ServerProperties testnavPdlProxy;
    private ServerProperties testnavPersonService;
    private ServerProperties testnavTpsMessagingService;
    private ServerProperties yrkesskadeProxy;
}