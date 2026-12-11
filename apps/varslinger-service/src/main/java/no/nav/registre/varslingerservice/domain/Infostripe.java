package no.nav.registre.varslingerservice.domain;

import java.time.LocalDateTime;

public record Infostripe(Long id, String title, String message, InfostripeType type,
                        LocalDateTime start, LocalDateTime expires) {
}
