package no.nav.dolly.proxy.route;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import static lombok.AccessLevel.PACKAGE;

@Configuration
@ConfigurationProperties(prefix = "app.targets")
@NoArgsConstructor(access = PACKAGE)
@Getter
@Setter
class Targets {

    String aaregServices;
    String aaregVedlikehold;
    String arenaForvalteren;
    String arenaOrds;
    String brregstub;
    String dokarkiv;
    String ereg;
    String eregDolly;
    String fullmakt;
    String henvendelse;
    String histark;
    String inntektstub;
    String inst;
    String kelvinAap;
    String kontoregister;
    String skattekortQ1;
    String skattekortQ2;
    String krrstub;
    String medl;
    String norg2;
    String pdlApi;
    String pdlApiQ1;
    String pdlElastic;
    String pdlIdenthendelse;
    String pdlTestdata;
    String pensjon;
    String pensjonAfp;
    String pensjonSamboer;
    String oppfoelging;
    String oppfoelgingsvedtak14a;
    String saf;
    String sigrunstub;
    String skjermingsregister;
    String sykemelding;
    String udistub;
    String batch;
}
