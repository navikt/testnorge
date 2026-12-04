package no.nav.dolly.repository;

import no.nav.dolly.domain.jpa.Bestilling;
import no.nav.dolly.domain.projection.AdferdFragment;
import no.nav.dolly.domain.projection.BestillingerFragment;
import no.nav.dolly.domain.projection.DollyTeamFragment;
import no.nav.dolly.domain.projection.BestillingBrukerFragment;
import no.nav.dolly.domain.projection.OrganisasjonFragment;
import no.nav.dolly.domain.projection.OversiktFragment;
import no.nav.dolly.domain.projection.BestillingFragment;
import no.nav.dolly.domain.projection.TeamFragment;
import org.springframework.data.domain.Pageable;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.reactive.ReactiveSortingRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface BestillingRepository extends ReactiveSortingRepository<Bestilling, Long> {

    Mono<Void> deleteAll();

    Mono<Bestilling> findById(Long id);

    @Query("""
            select b.id, b.best_kriterier as bestkriterier, b.miljoer, br.brukertype, br.bruker_id from bestilling b
            join bruker br on br.id = b.bruker_id
            where b.opprett_fra_gruppe is null
            and b.gjenopprettet_fra_ident is null
            and b.opprettet_fra_id is null
            order by b.id desc
            """)
    Flux<BestillingBrukerFragment> findByOrderByIdDesc();

    @Query("""
           select b.sist_oppdatert::date dato,
           case
                  when b.pdl_import is not null then cardinality(string_to_array(b.pdl_import, ','))
                  when b.opprett_fra_identer is not null then cardinality(string_to_array(b.opprett_fra_identer, ','))
                  else b.antall_identer
           end as antall,
           case
                  when b.opprettet_fra_id is not null then 'GJENOPPRETTING'
                  when b.gjenopprettet_fra_ident is not null then 'GJENOPPRETTING'
                  when b.opprett_fra_gruppe is not null then 'GJENOPPRETTING'
                  else 'NYBESTILLING'
           end as bestillingtype,
           case
                  when b.pdl_import is not null then cardinality(string_to_array(b.pdl_import, ','))
                  else 0
           end as antalltestnorge
           from bestilling b
           join bruker br on br.id = b.bruker_id
           where br.bruker_id = :brukerId
           order by b.id desc
           """)
    Flux<BestillingBrukerFragment> findByBrukerIdOrderByIdDesc(String brukerId);

    @Query("""
           select b.best_kriterier bestkriterier, b.sist_oppdatert::date dato,
           case
                  when b.pdl_import is not null then cardinality(string_to_array(b.pdl_import, ','))
                  when b.opprett_fra_identer is not null then cardinality(string_to_array(b.opprett_fra_identer, ','))
                  else b.antall_identer
           end as antall,
           case
                  when b.pdl_import is not null then cardinality(string_to_array(b.pdl_import, ','))
                  else 0
           end as antalltestnorge
           from bestilling b
           join bruker br on br.id = b.bruker_id
           where br.bruker_id = :brukerId
           and to_char(b.sist_oppdatert, 'YYYY-MM') = :yearMonth
           and b.opprettet_fra_id is null
           and b.gjenopprettet_fra_ident is null
           and b.opprett_fra_gruppe is null
           and b.best_kriterier is not null
           order by b.id desc
           """)
    Flux<BestillingBrukerFragment> findKriterierByBrukerIdOrderByIdDesc(String brukerId, String yearMonth);

    Mono<Void> deleteById(Long id);

    Flux<Bestilling> findByGruppeId(Long gruppeId);

    Mono<Integer> countByGruppeId(Long gruppeId);

    @Query("""
            select b.id as id, g.navn as navn
            from Bestilling b
            join gruppe g on b.gruppe_id = g.id
            join bruker br on g.opprettet_av = br.id
            where (
               coalesce(cardinality(:brukerIds), 0) = 0
               or cast(br.bruker_id as text) = any(:brukerIds)
            )
            and (
                :id is null
                or length(:id) = 0
                or cast(b.id as varchar) ilike concat('%', :id, '%')
            )
            and (
                :gruppenavn is null
                or length(:gruppenavn) = 0
                or g.navn ilike concat('%', :gruppenavn, '%')
            )
            order by b.id
            fetch first 10 rows only
            """)
    Flux<BestillingFragment> findByIdAndGruppeNavnAndBrukere(@Param("id") String id,
                                                             @Param("gruppenavn") String gruppenavn,
                                                             @Param("brukerIds") String[] brukerIds);

    Mono<Bestilling> save(Bestilling bestilling);

    @Query("""
            select position-1
            from (
            select b.id, row_number() over (order by b.id desc) as position
            from bestilling b
            where b.gruppe_id = :gruppeId
            ) result
            where id = :bestillingId
            """)
    Mono<Integer> getPaginertBestillingIndex(@Param("bestillingId") Long bestillingId, @Param("gruppeId") Long gruppe);

    @Query("""
            select * from Bestilling b
            join Bestilling_Progress bp on b.id = bp.bestilling_id
            where bp.ident = :ident
            order by b.id
            """)
    Flux<Bestilling> findBestillingerByIdent(@Param("ident") String ident);

    @Query("""
            select b.* from Bestilling b
            join Bestilling_Progress bp on b.id = bp.bestilling_id
            and bp.ident in (:identer) order by b.id
            """)
    Flux<Bestilling> findBestillingerByIdentIn(@Param("identer") Collection<String> identer);

    Flux<Bestilling> findByGruppeIdOrderByIdDesc(Long gruppeId, Pageable pageable);

    @Modifying
    Mono<Void> deleteByGruppeId(Long gruppeId);

    @Modifying
    @Query("""
            delete from Bestilling b
            where b.id = :bestillingId
            and not exists (select *
                            from Bestilling_Progress bp
                            where bp.bestilling_id = :bestillingId)
            and not exists (select *
                            from transaksjon_mapping tm
                            where tm.bestilling_id = :bestillingId)
            """)
    Mono<Void> deleteBestillingWithNoChildren(@Param("bestillingId") Long bestillingId);

    @Modifying
    @Query("""
            update Bestilling b
            set ident = :newIdent where ident = :oldIdent
            """)
    Mono<Bestilling> swapIdent(@Param(value = "oldIdent") String oldIdent, @Param(value = "newIdent") String newIdent);

    @Query("""
            select * from bestilling b
            where id = :id for update
            """)
    Mono<Bestilling> findByIdAndLock(@Param("id") Long id);

    @Modifying
    @Query("""
            update Bestilling b
            set ferdig = true,
            stoppet = true
            where b.ferdig = false
            """)
    Mono<Integer> stopAllUnfinished();

    @Query("""
            select count(*) from bestilling b
            where b.ferdig = false
            """)
    Mono<Long> countUnfinished();

    @Query("""
            select count(*) from bestilling b
            where b.ferdig = false
            and b.sist_oppdatert < :sistOppdatertFoer
            """)
    Mono<Long> countUnfinishedNotUpdatedSince(@Param("sistOppdatertFoer") LocalDateTime sistOppdatertFoer);

    Flux<Bestilling> findByIdIn(List<Long> id);

    @Query("""
            select count(*) personer,
                   b.sist_oppdatert::date dato,
                   b.id bestillingId,
                   case
                      when b.opprettet_fra_id is not null then 'GJENOPPRETTING'
                      when b.gjenopprettet_fra_ident is not null then 'GJENOPPRETTING'
                      when b.opprett_fra_gruppe is not null then 'GJENOPPRETTING'
                      else 'NYBESTILLING'
                   end as gjenopprettStatus,
                   bp.master as master
            from bestilling b
            join bestilling_progress bp on b.id = bp.bestilling_id
            and to_char(b.sist_oppdatert, 'YYYY-MM') = :yearMonth
            group by dato, bestillingId, gjenopprettStatus, master
            order by dato
            """)
    Flux<BestillingerFragment> findBestillingerOrderBySistOppdatert(String yearMonth);

    @Query("""
            select count(*) antall, to_char(b.sist_oppdatert, 'YYYY-MM') interval, br.epost
            from bestilling b
            join bruker br on br.id = b.bruker_id
            and br.brukertype = 'AZURE'
            and br.epost is not null
            group by interval, br.epost
            order by interval desc;
            """)
    Flux<TeamFragment> findBestillingerForTeamsOrderBySistOppdatert();

    @Query("""
            select count(*) antall, to_char(b.sist_oppdatert, 'YYYY-MM') interval, br.bruker_id brukerId
            from bestilling b
            join bruker br on br.id = b.bruker_id
            and br.brukertype = 'BANKID'
            group by interval, brukerId
            order by interval desc;
            """)
    Flux<OrganisasjonFragment> findBestillingerForOrganisasjonerOrderBySistOppdatert();

    @Query("""
            select count(*) antall, to_char(b.sist_oppdatert, 'YYYY-MM') interval,
                   t.navn || '|' || coalesce(t.beskrivelse, '') || '|' || t.bruker_id informasjon
            from bestilling b
            join bruker br on br.id = b.bruker_id
            join team t on t.bruker_id = br.id
            and br.brukertype = 'TEAM'
            group by interval, informasjon
            order by interval desc;
            """)
    Flux<DollyTeamFragment> findBestillingerForDollyTeamsOrderBySistOppdatert();

    @Query("""
              SELECT TO_CHAR(b.sist_oppdatert, 'YYYY-MM') maaned,
                 COUNT(*) antall,
                 CASE
                      when b.opprettet_fra_id is not null then 'GJENOPPRETTING'
                      when b.gjenopprettet_fra_ident is not null then 'GJENOPPRETTING'
                      when b.opprett_fra_gruppe is not null then 'GJENOPPRETTING'
                      else 'NYBESTILLING'
                   END gjenopprettStatus
              FROM bestilling b
              JOIN bestilling_progress bp ON b.id = bp.bestilling_id
              GROUP BY maaned, gjenopprettStatus
              ORDER BY maaned DESC;
            """)
    Flux<OversiktFragment> findByAvailIntervals();

    @Query("""
          select b.id as id, b.best_kriterier as bestkriterier, b.sist_oppdatert::date as dato,
          case
            when b.pdl_import is not null then cardinality(string_to_array(b.pdl_import, ','))
            when b.opprett_fra_identer is not null then cardinality(string_to_array(b.opprett_fra_identer, ','))
            else b.antall_identer
          end as antall,
          case
            when b.pdl_import is not null then cardinality(string_to_array(b.pdl_import, ','))
            else 0
          end as antalltestnorge
          from bestilling b
          where to_char(b.sist_oppdatert, 'YYYY-MM') = :interval
          and b.opprettet_fra_id is null
          and b.gjenopprettet_fra_ident is null
          and b.opprett_fra_gruppe is null
          """)
    Flux<AdferdFragment> findByBestKriterier(String interval);
}