package no.nav.dolly.bestilling;

import ma.glasnost.orika.MapperFacade;
import no.nav.dolly.bestilling.aareg.AaregClient;
import no.nav.dolly.bestilling.aareg.AaregConsumer;
import no.nav.dolly.bestilling.arenaforvalter.ArenaForvalterClient;
import no.nav.dolly.bestilling.arenaforvalter.ArenaForvalterConsumer;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaAap115Service;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaAapService;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaBrukerService;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaDagpengerService;
import no.nav.dolly.bestilling.arenaforvalter.service.ArenaStansYtelseService;
import no.nav.dolly.bestilling.dokarkiv.DokarkivClient;
import no.nav.dolly.bestilling.dokarkiv.DokarkivConsumer;
import no.nav.dolly.bestilling.inntektsmelding.InntektsmeldingClient;
import no.nav.dolly.bestilling.inntektsmelding.InntektsmeldingConsumer;
import no.nav.dolly.bestilling.instdata.InstdataClient;
import no.nav.dolly.bestilling.instdata.InstdataConsumer;
import no.nav.dolly.bestilling.instdata.service.InstKdiHendelseService;
import no.nav.dolly.bestilling.pensjonforvalter.PensjonforvalterClient;
import no.nav.dolly.bestilling.pensjonforvalter.PensjonforvalterConsumer;
import no.nav.dolly.bestilling.pensjonforvalter.service.PensjonPdlPersonService;
import no.nav.dolly.bestilling.pensjonforvalter.service.PensjonPensjonsdataService;
import no.nav.dolly.bestilling.pensjonforvalter.service.PensjonPersondataService;
import no.nav.dolly.bestilling.pensjonforvalter.service.PensjonVedtakService;
import no.nav.dolly.bestilling.personservice.PersonServiceConsumer;
import no.nav.dolly.config.ApplicationConfig;
import no.nav.dolly.consumer.dokumentarkiv.SafConsumer;
import no.nav.dolly.errorhandling.ErrorStatusDecoder;
import no.nav.dolly.repository.BestillingRepository;
import no.nav.dolly.repository.TransaksjonMappingRepository;
import no.nav.dolly.service.DokumentService;
import no.nav.dolly.service.TransactionHelperService;
import no.nav.dolly.service.TransaksjonMappingService;
import no.nav.testnav.libs.dto.dollybackend.v1.RsDollyUtvidetBestilling;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsAareg;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.aareg.RsOrganisasjon;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.arena.Arenadata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.dokarkiv.RsDokarkiv;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inntektsmeldingstub.RsInntektsmelding;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inst.RsInstdata;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.inst.RsInstdataKdi;
import no.nav.testnav.libs.dto.dollybackend.v1.registre.pensjon.PensjonData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ClientEnvironmentValidationTest {

    @ParameterizedTest(name = "{0}")
    @MethodSource("environmentDependentClients")
    void shouldRequireEnvironmentOnlyWhenSystemIsRequested(
            String name, ClientRegister client, Consumer<RsDollyUtvidetBestilling> configure) {

        var bestilling = new RsDollyUtvidetBestilling();
        StepVerifier.create(client.validate(bestilling)).verifyComplete();

        configure.accept(bestilling);
        StepVerifier.create(client.validate(bestilling))
                .assertNext(message -> assertThat(message).contains("environments"))
                .verifyComplete();

        bestilling.setEnvironments(Set.of("q2"));
        StepVerifier.create(client.validate(bestilling)).verifyComplete();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("environmentDependentClients")
    void shouldTreatBlankEnvironmentValuesAsMissing(
            String name, ClientRegister client, Consumer<RsDollyUtvidetBestilling> configure) {

        var bestilling = new RsDollyUtvidetBestilling();
        configure.accept(bestilling);
        bestilling.setEnvironments(Set.of("", " "));

        StepVerifier.create(client.validate(bestilling))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void shouldNotRequireEnvironmentForIgnoredArbeidsforholdWithoutEmployer() {

        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setAareg(List.of(new RsAareg()));

        StepVerifier.create(aaregClient().validate(bestilling)).verifyComplete();
    }

    @Test
    void shouldNotRequireEnvironmentForEmptyPensionData() {

        var bestilling = new RsDollyUtvidetBestilling();
        bestilling.setPensjonforvalter(new PensjonData());

        StepVerifier.create(pensjonClient().validate(bestilling)).verifyComplete();
    }

    private static Stream<Arguments> environmentDependentClients() {
        return Stream.of(
                scenario("Aareg", aaregClient(), bestilling ->
                        bestilling.setAareg(List.of(RsAareg.builder().arbeidsgiver(new RsOrganisasjon()).build()))),
                scenario("Arena", new ArenaForvalterClient(
                                mock(ApplicationConfig.class), mock(ArenaAap115Service.class), mock(ArenaAapService.class),
                                mock(ArenaBrukerService.class), mock(ArenaDagpengerService.class),
                                mock(ArenaForvalterConsumer.class), mock(ArenaStansYtelseService.class),
                                mock(TransactionHelperService.class)),
                        bestilling -> bestilling.setArenaforvalter(new Arenadata())),
                scenario("Dokarkiv", new DokarkivClient(
                                mock(DokarkivConsumer.class), mock(DokumentService.class), mock(ErrorStatusDecoder.class),
                                mock(MapperFacade.class), mock(JsonMapper.class), mock(PersonServiceConsumer.class),
                                mock(SafConsumer.class), mock(TransactionHelperService.class), mock(TransaksjonMappingService.class)),
                        bestilling -> bestilling.setDokarkiv(List.of(new RsDokarkiv()))),
                scenario("Inntektsmelding", new InntektsmeldingClient(
                                mock(ApplicationConfig.class), mock(ErrorStatusDecoder.class), mock(InntektsmeldingConsumer.class),
                                mock(MapperFacade.class), mock(JsonMapper.class), mock(SafConsumer.class),
                                mock(TransactionHelperService.class), mock(TransaksjonMappingService.class)),
                        bestilling -> bestilling.setInntektsmelding(new RsInntektsmelding())),
                scenario("Instdata", instdataClient(),
                        bestilling -> bestilling.setInstdata(List.of(new RsInstdata()))),
                scenario("Instdata KDI", instdataClient(),
                        bestilling -> bestilling.setInstdataKdi(new RsInstdataKdi())),
                scenario("Pensjon", pensjonClient(),
                        bestilling -> bestilling.setPensjonforvalter(PensjonData.builder()
                                .inntekt(new PensjonData.PoppInntekt()).build())));
    }

    private static Arguments scenario(
            String name, ClientRegister client, Consumer<RsDollyUtvidetBestilling> configure) {
        return Arguments.of(name, client, configure);
    }

    private static AaregClient aaregClient() {
        return new AaregClient(mock(AaregConsumer.class), mock(ApplicationConfig.class), mock(ErrorStatusDecoder.class),
                mock(MapperFacade.class), mock(TransactionHelperService.class));
    }

    private static InstdataClient instdataClient() {
        return new InstdataClient(mock(ErrorStatusDecoder.class), mock(InstKdiHendelseService.class),
                mock(InstdataConsumer.class), mock(JsonMapper.class), mock(MapperFacade.class),
                mock(TransactionHelperService.class), mock(TransaksjonMappingRepository.class), mock(BestillingRepository.class));
    }

    private static PensjonforvalterClient pensjonClient() {
        return new PensjonforvalterClient(mock(ApplicationConfig.class), mock(PensjonPdlPersonService.class),
                mock(PensjonPensjonsdataService.class), mock(PensjonPersondataService.class), mock(PensjonVedtakService.class),
                mock(PensjonforvalterConsumer.class), mock(TransactionHelperService.class));
    }
}
