package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.EquipmentCreateRequest;
import com.farm.equipmentRental.dto.EquipmentResponse;
import com.farm.equipmentRental.dto.EquipmentUpdateRequest;
import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUserService currentUserService;
    private final SupabaseStorageService supabaseStorageService;
    
    public EquipmentService(
            EquipmentRepository equipmentRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository,
            CurrentUserService currentUserService,
            SupabaseStorageService supabaseStorageService) {

        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.currentUserService = currentUserService;
        this.supabaseStorageService = supabaseStorageService;
    }

    /**
     * Create equipment and optionally upload its image.
     */
    @Transactional
    public EquipmentResponse createEquipment(
            EquipmentCreateRequest request,
            MultipartFile image) throws IOException {

        User owner = currentUserService.getCurrentUser();

        if (request.getDailyRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException(
                    "Daily rate cannot be negative");
        }

        BigDecimal securityDeposit =
                request.getSecurityDeposit() != null
                        ? request.getSecurityDeposit()
                        : BigDecimal.ZERO;

        if (securityDeposit.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException(
                    "Security deposit cannot be negative");
        }

        Equipment equipment = new Equipment();

        equipment.setName(request.getName().trim());
        equipment.setDescription(request.getDescription().trim());
        equipment.setCategory(request.getCategory());
        equipment.setDailyRate(request.getDailyRate());
        equipment.setSecurityDeposit(securityDeposit);

        equipment.setAvailable(
                request.getAvailable() != null
                        ? request.getAvailable()
                        : true);

        equipment.setStatus(
                request.getStatus() != null
                        ? request.getStatus()
                        : EquipmentStatus.AVAILABLE);

        // The image path comes from Supabase, not the request.
        equipment.setImageUrl(null);

        equipment.setVillage(request.getVillage().trim());
        equipment.setDistrict(request.getDistrict().trim());
        equipment.setState(request.getState().trim());

        equipment.setPostalCode(
                request.getPostalCode() != null
                        ? request.getPostalCode().trim()
                        : null);

        equipment.setOwner(owner);

        // Save first to generate the equipment ID.
        Equipment savedEquipment =
                equipmentRepository.save(equipment);
        if (image != null && !image.isEmpty()) {
            try {
                String imagePath =
                        supabaseStorageService.uploadImage(image);

                savedEquipment.setImageUrl(imagePath);

                savedEquipment =
                        equipmentRepository.save(savedEquipment);

            } catch (IOException | RuntimeException exception) {
                // Roll back the database transaction.
                // Note: this does not automatically delete a file
                // that was already uploaded to Supabase.
                throw new RuntimeException(
                        "Equipment image upload failed. "
                                + "Please retry the request.",
                        exception);
            }
        }

        return EquipmentResponse.fromEntity(savedEquipment);
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getAllEquipment() {
        return equipmentRepository.findAll()
                .stream()
                .map(EquipmentResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getAvailableEquipment() {
        return equipmentRepository
                .findByAvailableTrueAndStatus(EquipmentStatus.AVAILABLE)
                .stream()
                .map(EquipmentResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getMyEquipment() {
        User currentUser = currentUserService.getCurrentUser();

        return equipmentRepository.findByOwnerId(currentUser.getId())
                .stream()
                .map(EquipmentResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentResponse getEquipmentById(Long id) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Equipment not found with id: " + id));

        return EquipmentResponse.fromEntity(equipment);
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> getEquipmentByOwner(Long ownerId) {
        if (!userRepository.existsById(ownerId)) {
            throw new ResourceNotFoundException(
                    "Owner not found with id: " + ownerId);
        }

        return equipmentRepository.findByOwnerId(ownerId)
                .stream()
                .map(EquipmentResponse::fromEntity)
                .toList();
    }

    @Transactional
    public EquipmentResponse updateEquipment(
            Long id,
            EquipmentUpdateRequest request) {

        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Equipment not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();

        boolean isOwner = equipment.getOwner() != null
                && equipment.getOwner().getId()
                .equals(currentUser.getId());

        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException(
                    "You are not authorized to update this equipment");
        }

        if (request.getName() != null
                && !request.getName().isBlank()) {
            equipment.setName(request.getName().trim());
        }

        if (request.getDescription() != null
                && !request.getDescription().isBlank()) {
            equipment.setDescription(request.getDescription().trim());
        }

        if (request.getCategory() != null) {
            equipment.setCategory(request.getCategory());
        }

        if (request.getDailyRate() != null) {
            if (request.getDailyRate().compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException(
                        "Daily rate cannot be negative");
            }
            equipment.setDailyRate(request.getDailyRate());
        }

        if (request.getSecurityDeposit() != null) {
            if (request.getSecurityDeposit()
                    .compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException(
                        "Security deposit cannot be negative");
            }
            equipment.setSecurityDeposit(
                    request.getSecurityDeposit());
        }

        if (request.getAvailable() != null) {
            equipment.setAvailable(request.getAvailable());
        }

        if (request.getStatus() != null) {
            equipment.setStatus(request.getStatus());
        }

        // Do not allow client-supplied URLs to overwrite the
        // Supabase-managed image path.

        if (request.getVillage() != null
                && !request.getVillage().isBlank()) {
            equipment.setVillage(request.getVillage().trim());
        }

        if (request.getDistrict() != null
                && !request.getDistrict().isBlank()) {
            equipment.setDistrict(request.getDistrict().trim());
        }

        if (request.getState() != null
                && !request.getState().isBlank()) {
            equipment.setState(request.getState().trim());
        }

        if (request.getPostalCode() != null) {
            equipment.setPostalCode(request.getPostalCode().trim());
        }

        Equipment updated = equipmentRepository.save(equipment);

        return EquipmentResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteEquipment(Long id) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Equipment not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();

        boolean isOwner = equipment.getOwner() != null
                && equipment.getOwner().getId()
                .equals(currentUser.getId());

        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException(
                    "You are not authorized to delete this equipment");
        }

        List<BookingStatus> activeStatuses = List.of(
                BookingStatus.PENDING,
                BookingStatus.APPROVED,
                BookingStatus.ACTIVE);

        boolean hasActiveBookings =
                !bookingRepository
                        .findByEquipmentIdAndStatusIn(id, activeStatuses)
                        .isEmpty();

        if (hasActiveBookings) {
            throw new ConflictException(
                    "Cannot delete equipment with active or pending bookings");
        }

        equipmentRepository.delete(equipment);
    }
}
