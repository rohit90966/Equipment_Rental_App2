package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Equipment e WHERE e.id = :id")
    Optional<Equipment> findByIdForUpdate(@Param("id") Long id);

    List<Equipment> findByAvailableTrue();

    List<Equipment> findByAvailableTrueAndStatus(EquipmentStatus status);

    List<Equipment> findByOwnerId(Long ownerId);

    List<Equipment> findByStatus(EquipmentStatus status);

    // Admin queries
    long countByStatus(EquipmentStatus status);

    Page<Equipment> findByCategory(EquipmentCategory category, Pageable pageable);

    Page<Equipment> findByAvailable(boolean available, Pageable pageable);

    Page<Equipment> findByCategoryAndAvailable(EquipmentCategory category, boolean available, Pageable pageable);
}
