package com.mcmxciillan.axon.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.mcmxciillan.axon.model.AuditEvent;

public interface AuditEventRepository extends JpaRepository<AuditEvent, String> {
    Page<AuditEvent> findByObjectTypeAndObjectIdOrderByAtDesc(String objectType, String objectId, Pageable pageable);

    List<AuditEvent> findByObjectTypeAndObjectIdOrderByAtDesc(String objectType, String objectId);

    @Query("select e from AuditEvent e where e.objectType = :ot and e.objectId = :oid "
            + "and (:actor is null or lower(e.actor) like lower(concat('%', :actor, '%'))) "
            + "and (:action is null or e.action = :action) "
            + "and (:since is null or e.at >= :since) "
            + "and (:until is null or e.at <= :until) order by e.at desc")
    Page<AuditEvent> findFiltered(
            @Param("ot") String objectType,
            @Param("oid") String objectId,
            @Param("actor") String actor,
            @Param("action") String action,
            @Param("since") Instant since,
            @Param("until") Instant until,
            Pageable pageable);
}
