
package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.EquipmentCreateRequest;
import com.farm.equipmentRental.dto.EquipmentImageResponse;
import com.farm.equipmentRental.dto.EquipmentResponse;
import com.farm.equipmentRental.dto.EquipmentUpdateRequest;
import com.farm.equipmentRental.service.EquipmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    /**
     * Create equipment and optionally upload its primary image
     * in a single multipart/form-data request.
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EquipmentResponse> createEquipment(
            @Valid @ModelAttribute EquipmentCreateRequest request,
            @RequestParam(value = "image", required = false) MultipartFile image) throws IOException {

        EquipmentResponse response = equipmentService.createEquipment(request, image);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieve all equipment listings.
     */
    @GetMapping
    public ResponseEntity<List<EquipmentResponse>> getAllEquipment() {
        return ResponseEntity.ok(equipmentService.getAllEquipment());
    }

    /**
     * Retrieve available equipment.
     */
    @GetMapping("/available")
    public ResponseEntity<List<EquipmentResponse>> getAvailableEquipment() {
        return ResponseEntity.ok(equipmentService.getAvailableEquipment());
    }

    /**
     * Retrieve equipment belonging to the current user.
     */
    @GetMapping("/my-equipment")
    public ResponseEntity<List<EquipmentResponse>> getMyEquipment() {
        return ResponseEntity.ok(equipmentService.getMyEquipment());
    }

    /**
     * Find equipment near a geographic location using Haversine distance.
     * GET /api/equipment/nearby?lat=...&lng=...&radiusKm=10&category=...&maxPrice=...&available=true
     *
     * Returns results sorted by distance ascending. Excludes listings without coordinates.
     */
    @GetMapping("/nearby")
    public ResponseEntity<List<EquipmentResponse>> findNearby(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "10") double radiusKm,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean available) {

        List<EquipmentResponse> results = equipmentService.findNearby(lat, lng, radiusKm, category, maxPrice, available);
        return ResponseEntity.ok(results);
    }

    /**
     * Retrieve equipment by ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<EquipmentResponse> getEquipmentById(@PathVariable Long id) {
        return ResponseEntity.ok(equipmentService.getEquipmentById(id));
    }

    /**
     * Retrieve equipment belonging to a specific owner.
     */
    @GetMapping("/owner/{ownerId}")
    public ResponseEntity<List<EquipmentResponse>> getEquipmentByOwner(@PathVariable Long ownerId) {
        return ResponseEntity.ok(equipmentService.getEquipmentByOwner(ownerId));
    }

    /**
     * Update an equipment listing (JSON body).
     */
    @PutMapping("/{id}")
    public ResponseEntity<EquipmentResponse> updateEquipment(
            @PathVariable Long id,
            @Valid @RequestBody EquipmentUpdateRequest request) {
        return ResponseEntity.ok(equipmentService.updateEquipment(id, request));
    }

    /**
     * Delete an equipment listing.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEquipment(@PathVariable Long id) {
        equipmentService.deleteEquipment(id);
        return ResponseEntity.noContent().build();
    }

    // ─── Multi-Image Endpoints ────────────────────────────────────────────

    /**
     * GET /api/equipment/{id}/images — List all images for a listing.
     */
    @GetMapping("/{id}/images")
    public ResponseEntity<List<EquipmentImageResponse>> getImages(@PathVariable Long id) {
        return ResponseEntity.ok(equipmentService.getImages(id));
    }

    /**
     * POST /api/equipment/{id}/images — Upload an additional image (multipart/form-data, field "image").
     * Respects the configurable maximum images-per-listing limit.
     */
    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EquipmentImageResponse> addImage(
            @PathVariable Long id,
            @RequestParam("image") MultipartFile imageFile) throws IOException {

        EquipmentImageResponse response = equipmentService.addImage(id, imageFile);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * DELETE /api/equipment/{equipmentId}/images/{imageId} — Remove a specific image.
     * Only the equipment owner or an admin may delete images.
     */
    @DeleteMapping("/{equipmentId}/images/{imageId}")
    public ResponseEntity<Void> removeImage(
            @PathVariable Long equipmentId,
            @PathVariable Long imageId) {

        equipmentService.removeImage(equipmentId, imageId);
        return ResponseEntity.noContent().build();
    }
}
