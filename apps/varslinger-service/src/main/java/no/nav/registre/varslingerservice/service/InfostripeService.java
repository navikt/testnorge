package no.nav.registre.varslingerservice.service;

import lombok.RequiredArgsConstructor;
import no.nav.registre.varslingerservice.domain.Infostripe;
import no.nav.registre.varslingerservice.domain.InfostripeRequest;
import no.nav.registre.varslingerservice.repository.InfostripeRepository;
import no.nav.registre.varslingerservice.repository.model.InfostripeModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
@RequiredArgsConstructor
public class InfostripeService {

    private final InfostripeRepository infostripeRepository;

    public List<Infostripe> hentAlle(boolean inkluderFremtidige) {
        return infostripeRepository.findCurrent(inkluderFremtidige)
                .stream()
                .map(InfostripeService::toInfostripe)
                .toList();
    }

    public Infostripe opprett(InfostripeRequest request) {
        valider(request);
        return toInfostripe(infostripeRepository.save(toModel(request)));
    }

    @Transactional
    public void oppdater(long id, InfostripeRequest request) {
        valider(request);
        findById(id).oppdater(request.type(), trimToNull(request.title()), request.message(), request.start(), request.expires());
    }

    @Transactional
    public void slett(long id) {
        infostripeRepository.delete(findById(id));
    }

    private InfostripeModel findById(long id) {
        return infostripeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static void valider(InfostripeRequest request) {
        if (isNull(request.type()) || isBlank(request.message())
                || request.message().length() > 4000
                || (!isBlank(request.title()) && request.title().length() > 100)
                || (nonNull(request.start()) && nonNull(request.expires()) && request.expires().isBefore(request.start()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ugyldig innhold i infostripen.");
        }
    }

    private static InfostripeModel toModel(InfostripeRequest request) {
        return InfostripeModel.builder()
                .type(request.type())
                .title(trimToNull(request.title()))
                .message(request.message())
                .start(request.start())
                .expires(request.expires())
                .build();
    }

    private static Infostripe toInfostripe(InfostripeModel model) {
        return new Infostripe(
                model.getId(),
                model.getTitle(),
                model.getMessage(),
                model.getType(),
                model.getStart(),
                model.getExpires()
        );
    }

    private static String trimToNull(String value) {
        if (isNull(value)) {
            return null;
        }

        var trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
