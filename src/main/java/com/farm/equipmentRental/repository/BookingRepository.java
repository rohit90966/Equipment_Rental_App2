package com.farm.equipmentRental.repository;

import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByRenterId(Long renterId);

    List<Booking> findByEquipmentId(Long equipmentId);

    List<Booking> findByEquipmentIdAndStatusIn(Long equipmentId, Collection<BookingStatus> statuses);

    @Query("SELECT b FROM Booking b WHERE b.equipment.owner.id = :ownerId")
    List<Booking> findByEquipmentOwnerId(@Param("ownerId") Long ownerId);

    @Query("SELECT b FROM Booking b WHERE b.renter.id = :userId OR b.equipment.owner.id = :userId")
    List<Booking> findByRenterIdOrEquipmentOwnerId(@Param("userId") Long userId);

    @Query("SELECT b FROM Booking b WHERE b.equipment.id = :equipmentId " +
           "AND b.status IN :statuses " +
           "AND b.startDate <= :endDate AND b.endDate >= :startDate")
    List<Booking> findOverlappingBookings(
            @Param("equipmentId") Long equipmentId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("statuses") Collection<BookingStatus> statuses
    );

    // Admin queries
    long countByStatus(BookingStatus status);

    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);
}
