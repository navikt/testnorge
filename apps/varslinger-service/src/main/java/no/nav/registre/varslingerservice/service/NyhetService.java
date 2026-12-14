package no.nav.registre.varslingerservice.service;

import lombok.RequiredArgsConstructor;
import no.nav.registre.varslingerservice.domain.Nyhet;
import no.nav.registre.varslingerservice.domain.NyhetRequest;
import no.nav.registre.varslingerservice.repository.NyhetRepository;
import no.nav.registre.varslingerservice.repository.model.NyhetModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static java.util.Objects.isNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
@RequiredArgsConstructor
public class NyhetService {

    private final NyhetRepository nyhetRepository;

    public Nyhet hentSisteNyhet() {
        return nyhetRepository.findTopByOrderByIdDesc()
                .map(NyhetService::toNyhet)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fant ingen nyheter."));

    }

    public List<Nyhet> hentAlle() {
        return nyhetRepository.findAll()
                .stream()
                .map(NyhetService::toNyhet)
                .toList();
    }

    public Nyhet opprett(NyhetRequest request) {
        valider(request);
        return toNyhet(nyhetRepository.save(toModel(request)));
    }

    @Transactional
    public void oppdater(long id, NyhetRequest request) {
        valider(request);
        findById(id).oppdater(trimToNull(request.title()), request.beskrivelse(), request.message());
    }

    @Transactional
    public void slett(long id) {
        nyhetRepository.delete(findById(id));
    }

    private NyhetModel findById(long id) {
        return nyhetRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static void valider(NyhetRequest request) {
        if (isBlank(request.message()) || isBlank(request.beskrivelse()) || isBlank(request.title())
                || request.message().length() > 4000 || request.title().length() > 100
                || request.beskrivelse().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ugyldig innhold i nyheten.");
        }
    }

    private static NyhetModel toModel(NyhetRequest request) {
        return NyhetModel.builder()
                .title(trimToNull(request.title()))
                .beskrivelse(request.beskrivelse())
                .message(request.message())
                .build();
    }

    private static Nyhet toNyhet(NyhetModel model) {
        return new Nyhet(
                model.getId(),
                model.getTitle(),
                model.getBeskrivelse(),
                model.getMessage()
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