package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.EquipmentCreateRequest;
import com.farm.equipmentRental.dto.EquipmentImageResponse;
import com.farm.equipmentRental.dto.EquipmentResponse;
import com.farm.equipmentRental.dto.EquipmentUpdateRequest;
import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.EquipmentImage;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.EquipmentImageRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class EquipmentService {

    private static final Logger log = LoggerFactory.getLogger(EquipmentService.class);

    /** Maximum images allowed per equipment listing. Configurable via app property. */
    @Value("${app.equipment.max-images:5}")
    private int maxImagesPerListing;

    /** Earth radius in kilometres for Haversine calculation. */
    private static final double EARTH_RADIUS_KM = 6371.0;

    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUserService currentUserService;
    private final SupabaseStorageService supabaseStorageService;
    private final EquipmentImageRepository equipmentImageRepository;

    public EquipmentService(
            EquipmentRepository equipmentRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            CurrentUserService currentUserService,
            SupabaseStorageService supabaseStorageService,
            EquipmentImageRepository equipmentImageRepository) {

        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.currentUserService = currentUserService;
        this.supabaseStorageService = supabaseStorageService;
        this.equipmentImageRepository = equipmentImageRepository;
    }

    // ─── Create ───────────────────────────────────────────────────────────

    /**
     * Create equipment and optionally upload its primary image.
     */
    @Transactional
    public EquipmentResponse createEquipment(
            EquipmentCreateRequest request,
            MultipartFile image) throws IOException {

        User owner = currentUserService.getCurrentUser();
        log.info("Creating equipment listing. owner={}, name={}", owner.getEmail(), request.getName());

        if (request.getDailyRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Daily rate cannot be negative");
        }

        BigDecimal securityDeposit = request.getSecurityDeposit() != null
                ? request.getSecurityDeposit()
                : BigDecimal.ZERO;

        if (securityDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("Security deposit cannot be negative");
        }

        validateCoordinates(request.getLatitude(), request.getLongitude());

        Equipment equipment = new Equipment();
        equipment.setName(request.getName().trim());
        equipment.setDescription(request.getDescription().trim());
        equipment.setCategory(request.getCategory());
        equipment.setDailyRate(request.getDailyRate());
        equipment.setSecurityDeposit(securityDeposit);
        equipment.setAvailable(request.getAvailable() != null ? request.getAvailable() : true);
        equipment.setStatus(request.getStatus() != null ? request.getStatus() : EquipmentStatus.AVAILABLE);
        equipment.setImageUrl(null);
        equipment.setVillage(request.getVillage().trim());
        equipment.setDistrict(request.getDistrict().trim());
        equipment.setState(request.getState().trim());
        equipment.setPostalCode(request.getPostalCode() != null ? request.getPostalCode().trim() : null);
        equipment.setLatitude(request.getLatitude());
        equipment.setLongitude(request.getLongitude());
        equipment.setPickupAddress(request.getPickupAddress() != null ? request.getPickupAddress().trim() : null);
        equipment.setOwner(owner);

        Equipment savedEquipment = equipmentRepository.save(equipment);

        if (image != null && !image.isEmpty()) {
            try {
                String storagePath = supabaseStorageService.uploadImage(
                        image, "equipment/" + savedEquipment.getId() + "/");

                // Save legacy imageUrl for backward compatibility
                String publicUrl = supabaseStorageService.getPublicUrl(storagePath);
                savedEquipment.setImageUrl(publicUrl);

                // Also save an EquipmentImage record
                EquipmentImage equipmentImage = new EquipmentImage();
                equipmentImage.setEquipment(savedEquipment);
                equipmentImage.setStoragePath(storagePath);
                equipmentImage.setSortOrder(0);
                equipmentImageRepository.save(equipmentImage);

                savedEquipment = equipmentRepository.save(savedEquipment);
                log.info("Primary image uploaded for equipment #{}. path={}", savedEquipment.getId(), storagePath);

            } catch (IOException | RuntimeException ex) {
                log.error("Image upload failed for equipment #{}. Rolling back.", savedEquipment.getId(), ex);
                throw new RuntimeException(
                        "Equipment image upload failed. Please retry the request.", ex);
            }
        }

        log.info("Equipment created. id={}, owner={}", savedEquipment.getId(), owner.getEmail());
        return enrichWithImages(EquipmentResponse.fromEntity(savedEquipment));
    }

    // ─── Read ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getAllEquipment() {
        return equipmentRepository.findAll().stream()
                .map(e -> enrichWithImages(EquipmentResponse.fromEntity(e)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getAvailableEquipment() {
        return equipmentRepository
                .findByAvailableTrueAndStatus(EquipmentStatus.AVAILABLE)
                .stream()
                .map(e -> enrichWithImages(EquipmentResponse.fromEntity(e)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getMyEquipment() {
        User currentUser = currentUserService.getCurrentUser();
        return equipmentRepository.findByOwnerId(currentUser.getId()).stream()
                .map(e -> enrichWithImages(EquipmentResponse.fromEntity(e)))
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentResponse getEquipmentById(Long id) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found with id: " + id));
        return enrichWithImages(EquipmentResponse.fromEntity(equipment));
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getEquipmentByOwner(Long ownerId) {
        if (!userRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException("Owner not found with id: " + ownerId);
        }
        return equipmentRepository.findByOwnerId(ownerId).stream()
                .map(e -> enrichWithImages(EquipmentResponse.fromEntity(e)))
                .toList();
    }

    /**
     * Find equipment near a given location using the Haversine formula.
     * Excludes equipment without valid coordinates.
     * Filters are combined (AND logic).
     *
     * @param userLat   search origin latitude
     * @param userLng   search origin longitude
     * @param radiusKm  search radius in kilometres (max 200)
     * @param category  optional equipment category filter
     * @param maxPrice  optional maximum daily rate filter
     * @param available if true, only return available equipment
     * @return list sorted by distance ascending
     */
    @Transactional(readOnly = true)
    public List<EquipmentResponse> findNearby(
            double userLat, double userLng, double radiusKm,
            String category, BigDecimal maxPrice, Boolean available) {

        if (userLat < -90 || userLat > 90) throw new BadRequestException("Invalid latitude: " + userLat);
        if (userLng < -180 || userLng > 180) throw new BadRequestException("Invalid longitude: " + userLng);
        if (radiusKm <= 0 || radiusKm > 200) throw new BadRequestException("Radius must be between 1 and 200 km.");

        // Load all equipment and apply Haversine in memory.
        // For large datasets consider moving to a native PostGIS query.
        List<Equipment> candidates = equipmentRepository.findAll();

        List<EquipmentResponse> results = new ArrayList<>();
        for (Equipment e : candidates) {
            if (e.getLatitude() == null || e.getLongitude() == null) continue;
            if (available != null && available && (!e.isAvailable() || e.getStatus() != EquipmentStatus.AVAILABLE)) continue;
            if (category != null && !category.isBlank() && !e.getCategory().name().equalsIgnoreCase(category)) continue;
            if (maxPrice != null && e.getDailyRate().compareTo(maxPrice) > 0) continue;

            double dist = haversineKm(userLat, userLng, e.getLatitude(), e.getLongitude());
            if (dist > radiusKm) continue;

            EquipmentResponse resp = enrichWithImages(EquipmentResponse.fromEntity(e));
            resp.setDistanceKm(Math.round(dist * 10.0) / 10.0); // 1 decimal
            results.add(resp);
        }

        results.sort(Comparator.comparingDouble(r -> (r.getDistanceKm() != null ? r.getDistanceKm() : Double.MAX_VALUE)));
        log.debug("Nearby search: lat={}, lng={}, radius={}km → {} results", userLat, userLng, radiusKm, results.size());
        return results;
    }

    // ─── Update ───────────────────────────────────────────────────────────

    @Transactional
    public EquipmentResponse updateEquipment(Long id, EquipmentUpdateRequest request) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();
        boolean isOwner = equipment.getOwner() != null
                && equipment.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException("You are not authorized to update this equipment");
        }

        if (request.getName() != null && !request.getName().isBlank()) {
            equipment.setName(request.getName().trim());
        }
        if (request.getDescription() != null && !request.getDescription().isBlank()) {
            equipment.setDescription(request.getDescription().trim());
        }
        if (request.getCategory() != null) equipment.setCategory(request.getCategory());
        if (request.getDailyRate() != null) {
            if (request.getDailyRate().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Daily rate cannot be negative");
            }
            equipment.setDailyRate(request.getDailyRate());
        }
        if (request.getSecurityDeposit() != null) {
            if (request.getSecurityDeposit().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("Security deposit cannot be negative");
            }
            equipment.setSecurityDeposit(request.getSecurityDeposit());
        }
        if (request.getAvailable() != null) equipment.setAvailable(request.getAvailable());
        if (request.getStatus() != null) equipment.setStatus(request.getStatus());
        if (request.getVillage() != null && !request.getVillage().isBlank()) {
            equipment.setVillage(request.getVillage().trim());
        }
        if (request.getDistrict() != null && !request.getDistrict().isBlank()) {
            equipment.setDistrict(request.getDistrict().trim());
        }
        if (request.getState() != null && !request.getState().isBlank()) {
            equipment.setState(request.getState().trim());
        }
        if (request.getPostalCode() != null) equipment.setPostalCode(request.getPostalCode().trim());

        // Location fields
        if (request.getLatitude() != null || request.getLongitude() != null) {
            validateCoordinates(request.getLatitude(), request.getLongitude());
            equipment.setLatitude(request.getLatitude());
            equipment.setLongitude(request.getLongitude());
        }
        if (request.getPickupAddress() != null) equipment.setPickupAddress(request.getPickupAddress().trim());

        Equipment updated = equipmentRepository.save(equipment);
        log.info("Equipment #{} updated by user #{}", id, currentUser.getId());
        return enrichWithImages(EquipmentResponse.fromEntity(updated));
    }

    // ─── Multi-Image Operations ───────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<EquipmentImageResponse> getImages(Long equipmentId) {
        equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + equipmentId));
        return equipmentImageRepository.findByEquipmentIdOrderBySortOrderAsc(equipmentId).stream()
                .map(img -> EquipmentImageResponse.fromEntity(img, supabaseStorageService.getPublicUrlBase()))
                .toList();
    }

    @Transactional
    public EquipmentImageResponse addImage(Long equipmentId, MultipartFile imageFile) throws IOException {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + equipmentId));

        User currentUser = currentUserService.getCurrentUser();
        boolean isOwner = equipment.getOwner() != null
                && equipment.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException("Only the equipment owner can add images.");
        }

        long currentCount = equipmentImageRepository.countByEquipmentId(equipmentId);
        if (currentCount >= maxImagesPerListing) {
            throw new BadRequestException(
                    "Maximum of " + maxImagesPerListing + " images allowed per listing. Remove one before uploading.");
        }

        String storagePath = supabaseStorageService.uploadImage(
                imageFile, "equipment/" + equipmentId + "/");

        int nextSortOrder = equipmentImageRepository
                .findMaxSortOrderByEquipmentId(equipmentId)
                .map(max -> max + 1)
                .orElse(0);

        EquipmentImage image = new EquipmentImage();
        image.setEquipment(equipment);
        image.setStoragePath(storagePath);
        image.setSortOrder(nextSortOrder);
        EquipmentImage saved = equipmentImageRepository.save(image);

        // Keep legacy imageUrl pointed to the primary (sort_order=0) image
        if (nextSortOrder == 0) {
            equipment.setImageUrl(supabaseStorageService.getPublicUrl(storagePath));
            equipmentRepository.save(equipment);
        }

        log.info("Image added to equipment #{}. path={}", equipmentId, storagePath);
        return EquipmentImageResponse.fromEntity(saved, supabaseStorageService.getPublicUrlBase());
    }

    @Transactional
    public void removeImage(Long equipmentId, Long imageId) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + equipmentId));

        User currentUser = currentUserService.getCurrentUser();
        boolean isOwner = equipment.getOwner() != null
                && equipment.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException("Only the equipment owner can remove images.");
        }

        EquipmentImage image = equipmentImageRepository.findByIdAndEquipmentId(imageId, equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Image #" + imageId + " not found on equipment #" + equipmentId));

        String storagePath = image.getStoragePath();
        equipmentImageRepository.delete(image);

        // Delete from Supabase Storage AFTER database delete succeeds
        supabaseStorageService.deleteImage(storagePath);

        // Update legacy imageUrl to the new primary image or null
        List<EquipmentImage> remaining = equipmentImageRepository
                .findByEquipmentIdOrderBySortOrderAsc(equipmentId);
        String newPrimary = remaining.isEmpty() ? null
                : supabaseStorageService.getPublicUrl(remaining.get(0).getStoragePath());
        equipment.setImageUrl(newPrimary);
        equipmentRepository.save(equipment);

        log.info("Image #{} removed from equipment #{}. path={}", imageId, equipmentId, storagePath);
    }

    // ─── Delete ───────────────────────────────────────────────────────────

    @Transactional
    public void deleteEquipment(Long id) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();
        boolean isOwner = equipment.getOwner() != null
                && equipment.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException("You are not authorized to delete this equipment");
        }

        List<BookingStatus> activeStatuses = List.of(
                BookingStatus.PENDING, BookingStatus.APPROVED, BookingStatus.ACTIVE);

        if (!bookingRepository.findByEquipmentIdAndStatusIn(id, activeStatuses).isEmpty()) {
            throw new ConflictException("Cannot delete equipment with active or pending bookings");
        }

        // Remove storage objects before DB delete
        List<EquipmentImage> images = equipmentImageRepository.findByEquipmentIdOrderBySortOrderAsc(id);
        for (EquipmentImage img : images) {
            supabaseStorageService.deleteImage(img.getStoragePath());
        }
        // Cascade delete handles the equipment_images rows via ON DELETE CASCADE in DB
        equipmentRepository.delete(equipment);
        log.info("Equipment #{} deleted by user #{}", id, currentUser.getId());
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private EquipmentResponse enrichWithImages(EquipmentResponse response) {
        if (response == null || response.getId() == null) return response;
        List<EquipmentImage> images = equipmentImageRepository
                .findByEquipmentIdOrderBySortOrderAsc(response.getId());
        String base = supabaseStorageService.getPublicUrlBase();
        response.setImageUrls(images.stream()
                .map(img -> {
                    String p = img.getStoragePath();
                    if (p != null && (p.startsWith("/") || p.startsWith("http://") || p.startsWith("https://"))) {
                        return p;
                    }
                    return base + "/storage/v1/object/public/equipment-images/" + p;
                })
                .toList());
        return response;
    }

    private void validateCoordinates(Double lat, Double lng) {
        if (lat == null && lng == null) return; // both null = no location set, allowed
        if (lat == null || lng == null) {
            throw new BadRequestException("Both latitude and longitude must be provided together.");
        }
        if (lat < -90 || lat > 90) {
            throw new BadRequestException("Latitude must be between -90 and 90.");
        }
        if (lng < -180 || lng > 180) {
            throw new BadRequestException("Longitude must be between -180 and 180.");
        }
    }

    /**
     * Haversine great-circle distance formula.
     * @return distance in kilometres
     */
    private double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }
}
