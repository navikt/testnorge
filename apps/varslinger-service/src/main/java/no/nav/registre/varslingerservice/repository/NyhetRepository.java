package no.nav.registre.varslingerservice.repository;

import no.nav.registre.varslingerservice.repository.model.NyhetModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NyhetRepository extends JpaRepository<NyhetModel, Long> {

    Optional<NyhetModel> findTopByOrderByIdDesc();
}
