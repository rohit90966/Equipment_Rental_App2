package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.OperationalEvent;
import com.farm.equipmentRental.entity.OperationalEvent.Severity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface OperationalEventRepository extends JpaRepository<OperationalEvent, Long> {

    Page<OperationalEvent> findAll(Pageable pageable);

    Page<OperationalEvent> findBySeverity(Severity severity, Pageable pageable);

    Page<OperationalEvent> findByComponent(String component, Pageable pageable);

    @Query("""
        SELECT e FROM OperationalEvent e
        WHERE (:severity IS NULL OR e.severity = :severity)
          AND (:component IS NULL OR e.component = :component)
          AND (CAST(:from AS LocalDateTime) IS NULL OR e.timestamp >= :from)
          AND (CAST(:to AS LocalDateTime) IS NULL OR e.timestamp <= :to)
          AND (:search IS NULL OR LOWER(e.message) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%'))
               OR LOWER(e.operation) LIKE LOWER(CONCAT('%', CAST(:search AS String), '%')))
        """)
    Page<OperationalEvent> findWithFilters(
            @Param("severity") Severity severity,
            @Param("component") String component,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("search") String search,
            Pageable pageable
    );

    long countBySeverity(Severity severity);

    long countByTimestampAfter(LocalDateTime since);
}
