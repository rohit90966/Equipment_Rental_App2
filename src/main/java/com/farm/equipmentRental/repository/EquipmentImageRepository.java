package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.EquipmentImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentImageRepository extends JpaRepository<EquipmentImage, Long> {

    /** Returns all images for a listing, sorted by sort_order ascending. */
    List<EquipmentImage> findByEquipmentIdOrderBySortOrderAsc(Long equipmentId);

    /** Count images for a listing. */
    long countByEquipmentId(Long equipmentId);

    /** Find a specific image verifying it belongs to the given equipment. */
    Optional<EquipmentImage> findByIdAndEquipmentId(Long id, Long equipmentId);

    /** Delete all images for a listing (used when equipment is deleted). */
    void deleteAllByEquipmentId(Long equipmentId);

    @Query("SELECT MAX(ei.sortOrder) FROM EquipmentImage ei WHERE ei.equipment.id = :equipmentId")
    Optional<Integer> findMaxSortOrderByEquipmentId(@Param("equipmentId") Long equipmentId);
}
