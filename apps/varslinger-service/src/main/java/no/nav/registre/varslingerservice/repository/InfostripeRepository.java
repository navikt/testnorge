package no.nav.registre.varslingerservice.repository;

import no.nav.registre.varslingerservice.repository.model.InfostripeModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InfostripeRepository extends JpaRepository<InfostripeModel, Long> {

    @Query(value = """
            SELECT *
            FROM info_stripe i
            WHERE (:includeFuture = true OR i.start IS NULL OR i.start <= CURRENT_TIMESTAMP)
              AND (i.expires IS NULL OR i.expires >= CURRENT_TIMESTAMP)
            ORDER BY i.id DESC
            """, nativeQuery = true)
    List<InfostripeModel> findCurrent(@Param("includeFuture") boolean includeFuture);
}
