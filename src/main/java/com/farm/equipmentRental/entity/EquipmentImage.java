package com.farm.equipmentRental.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Stores metadata for a single image attached to an equipment listing.
 * The actual image binary is stored in Supabase Storage; only the storage path
 * and a public URL are persisted here.
 */
@Entity
@Table(
    name = "equipment_images",
    indexes = {
        @Index(name = "idx_equipment_images_equipment_id", columnList = "equipment_id"),
        @Index(name = "idx_equipment_images_sort_order", columnList = "equipment_id, sort_order")
    }
)
@Getter
@Setter
public class EquipmentImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    /**
     * Supabase Storage object path (e.g., "equipment/42/uuid.jpg").
     * Used for deletion and signed-URL generation.
     */
    @Column(nullable = false, length = 500)
    private String storagePath;

    /**
     * Display order (0 = primary/cover image).
     */
    @Column(nullable = false)
    private int sortOrder = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    @PrePersist
    protected void onCreate() {
        uploadedAt = LocalDateTime.now();
    }
}
