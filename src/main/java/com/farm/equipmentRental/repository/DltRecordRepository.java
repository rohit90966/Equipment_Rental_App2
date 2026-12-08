package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.DltRecord;
import com.farm.equipmentRental.entity.DltRecord.DltStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DltRecordRepository extends JpaRepository<DltRecord, Long> {

    Page<DltRecord> findByStatus(DltStatus status, Pageable pageable);

    long countByStatus(DltStatus status);
}
