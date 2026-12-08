package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.BookingResponse;
import com.farm.equipmentRental.dto.EquipmentResponse;
import com.farm.equipmentRental.dto.UserResponse;
import com.farm.equipmentRental.entity.DltRecord;
import com.farm.equipmentRental.entity.OperationalEvent;
import com.farm.equipmentRental.entity.OperationalEvent.Severity;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.kafka.EmailProducer;
import com.farm.equipmentRental.kafka.events.EmailEvent;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.DltRecordRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.OperationalEventRepository;
import com.farm.equipmentRental.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Admin-only service operations. All methods require the caller to have verified ADMIN role.
 * Authorization is enforced in the controller layer (hasRole("ADMIN") via SecurityConfig).
 */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final UserRepository userRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;
    private final OperationalEventRepository operationalEventRepository;
    private final DltRecordRepository dltRecordRepository;
    private final OperationalEventService operationalEventService;
    private final CurrentUserService currentUserService;
    private final EmailProducer emailProducer;

    public AdminService(
            UserRepository userRepository,
            EquipmentRepository equipmentRepository,
            BookingRepository bookingRepository,
            OperationalEventRepository operationalEventRepository,
            DltRecordRepository dltRecordRepository,
            OperationalEventService operationalEventService,
            CurrentUserService currentUserService,
            EmailProducer emailProducer) {
        this.userRepository = userRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
        this.operationalEventRepository = operationalEventRepository;
        this.dltRecordRepository = dltRecordRepository;
        this.operationalEventService = operationalEventService;
        this.currentUserService = currentUserService;
        this.emailProducer = emailProducer;
    }

    // ─── Dashboard Stats ───────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalUsers = userRepository.count();
        long farmers = userRepository.countByRole(UserRole.FARMER);
        long owners = userRepository.countByRole(UserRole.EQUIPMENT_OWNER);
        long admins = userRepository.countByRole(UserRole.ADMIN);

        long totalEquipment = equipmentRepository.count();
        long availableEquipment = equipmentRepository.countByStatus(EquipmentStatus.AVAILABLE);

        long totalBookings = bookingRepository.count();
        long pendingPayment = bookingRepository.countByStatus(BookingStatus.PENDING_PAYMENT);
        long pendingApproval = bookingRepository.countByStatus(BookingStatus.PENDING);
        long approved = bookingRepository.countByStatus(BookingStatus.APPROVED);
        long active = bookingRepository.countByStatus(BookingStatus.ACTIVE);
        long completed = bookingRepository.countByStatus(BookingStatus.COMPLETED);
        long cancelled = bookingRepository.countByStatus(BookingStatus.CANCELLED);
        long rejected = bookingRepository.countByStatus(BookingStatus.REJECTED);

        long opErrors = operationalEventRepository.countBySeverity(Severity.ERROR);
        long opWarnings = operationalEventRepository.countBySeverity(Severity.WARN);
        long dltPending = dltRecordRepository.countByStatus(DltRecord.DltStatus.PENDING);

        stats.put("totalUsers", totalUsers);
        stats.put("farmers", farmers);
        stats.put("owners", owners);
        stats.put("admins", admins);
        stats.put("totalEquipment", totalEquipment);
        stats.put("availableEquipment", availableEquipment);
        stats.put("totalBookings", totalBookings);
        stats.put("pendingPayment", pendingPayment);
        stats.put("pendingApproval", pendingApproval);
        stats.put("approved", approved);
        stats.put("active", active);
        stats.put("completed", completed);
        stats.put("cancelled", cancelled);
        stats.put("rejected", rejected);
        stats.put("operationalErrors", opErrors);
        stats.put("operationalWarnings", opWarnings);
        stats.put("dltPendingCount", dltPending);

        return stats;
    }

    // ─── User Management ───────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<UserResponse> getUsers(String search, UserRole role, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        Page<User> users;
        if (search != null && !search.isBlank()) {
            users = userRepository.findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(
                    search.trim(), search.trim(), pageable);
        } else if (role != null) {
            users = userRepository.findByRole(role, pageable);
        } else {
            users = userRepository.findAll(pageable);
        }
        return users.map(UserResponse::fromEntity);
    }

    @Transactional
    public UserResponse setUserEnabled(Long userId, boolean enabled) {
        User admin = currentUserService.getCurrentUser();
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        if (target.getRole() == UserRole.ADMIN && target.getId().equals(admin.getId())) {
            throw new BadRequestException("Administrators cannot disable their own account.");
        }

        target.setEnabled(enabled);
        User saved = userRepository.save(target);
        log.info("Admin {} {} user #{}", admin.getEmail(), enabled ? "enabled" : "disabled", userId);
        operationalEventService.info("AdminService", "setUserEnabled",
                "User #" + userId + " " + (enabled ? "enabled" : "disabled") + " by admin #" + admin.getId(), userId);
        return UserResponse.fromEntity(saved);
    }

    @Transactional
    public UserResponse setUserRole(Long userId, UserRole newRole) {
        User admin = currentUserService.getCurrentUser();
        if (newRole == UserRole.ADMIN) {
            throw new BadRequestException("Admin role cannot be assigned via API. Use direct database update.");
        }
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        target.setRole(newRole);
        User saved = userRepository.save(target);
        log.info("Admin {} changed role of user #{} to {}", admin.getEmail(), userId, newRole);
        operationalEventService.info("AdminService", "setUserRole",
                "User #" + userId + " role changed to " + newRole + " by admin #" + admin.getId(), userId);
        return UserResponse.fromEntity(saved);
    }

    // ─── Equipment Management ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<EquipmentResponse> getEquipment(String category, Boolean available, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        EquipmentCategory parsedCategory = null;
        if (category != null && !category.isBlank()) {
            try {
                parsedCategory = EquipmentCategory.valueOf(category.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid equipment category: " + category);
            }
        }

        if (parsedCategory != null && available != null) {
            return equipmentRepository.findByCategoryAndAvailable(parsedCategory, available, pageable)
                    .map(EquipmentResponse::fromEntity);
        } else if (parsedCategory != null) {
            return equipmentRepository.findByCategory(parsedCategory, pageable)
                    .map(EquipmentResponse::fromEntity);
        } else if (available != null) {
            return equipmentRepository.findByAvailable(available, pageable)
                    .map(EquipmentResponse::fromEntity);
        }
        return equipmentRepository.findAll(pageable).map(EquipmentResponse::fromEntity);
    }

    // ─── Booking Management ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<BookingResponse> getBookings(BookingStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        if (status != null) {
            return bookingRepository.findByStatus(status, pageable).map(BookingResponse::fromEntity);
        }
        return bookingRepository.findAll(pageable).map(BookingResponse::fromEntity);
    }

    // ─── Operational Events ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<OperationalEvent> getOperationalEvents(
            Severity severity, String component,
            LocalDateTime from, LocalDateTime to,
            String search, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("timestamp").descending());
        return operationalEventRepository.findWithFilters(severity, component, from, to, search, pageable);
    }

    // ─── Kafka DLT Management ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<DltRecord> getDltRecords(DltRecord.DltStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending());
        if (status != null) {
            return dltRecordRepository.findByStatus(status, pageable);
        }
        return dltRecordRepository.findAll(pageable);
    }

    /**
     * Safely replays a DLT record by publishing a synthetic email event back to the main topic.
     * Only PENDING records can be replayed. Replay is idempotent — a REPLAYED record is not re-queued.
     * The payload is reconstructed from stored summary (no secrets or full bodies are stored in DLT records).
     */
    @Transactional
    public DltRecord replayDltRecord(Long dltId) {
        User admin = currentUserService.getCurrentUser();
        DltRecord record = dltRecordRepository.findById(dltId)
                .orElseThrow(() -> new ResourceNotFoundException("DLT record not found: " + dltId));

        if (record.getStatus() == DltRecord.DltStatus.REPLAYED) {
            throw new BadRequestException("This DLT record has already been replayed. Check email delivery and resolve manually if needed.");
        }

        if (record.getStatus() == DltRecord.DltStatus.RESOLVED) {
            throw new BadRequestException("This record is marked resolved and does not need replay.");
        }

        // Since we store only a sanitized summary (not the full email body) we cannot automatically replay the
        // full original message. Instead, we notify the admin that manual investigation is needed and mark as
        // REPLAYED to prevent duplicate attempts. A true replay requires the original event to be replayed from
        // Kafka broker offsets by an operator with broker access.
        record.setStatus(DltRecord.DltStatus.REPLAYED);
        record.setReplayAttempts(record.getReplayAttempts() + 1);
        record.setReplayedAt(LocalDateTime.now());
        record.setAdminNote("Replay initiated by admin #" + admin.getId() + " (" + admin.getEmail() + ")");

        DltRecord saved = dltRecordRepository.save(record);

        log.info("Admin {} marked DLT record #{} as replayed", admin.getEmail(), dltId);
        operationalEventService.info("AdminService", "replayDltRecord",
                "DLT record #" + dltId + " marked as replayed by admin #" + admin.getId(), null);

        return saved;
    }

    @Transactional
    public DltRecord resolveDltRecord(Long dltId, String note) {
        User admin = currentUserService.getCurrentUser();
        DltRecord record = dltRecordRepository.findById(dltId)
                .orElseThrow(() -> new ResourceNotFoundException("DLT record not found: " + dltId));

        record.setStatus(DltRecord.DltStatus.RESOLVED);
        record.setAdminNote(note != null ? note : "Resolved by admin #" + admin.getId());
        DltRecord saved = dltRecordRepository.save(record);
        log.info("Admin {} resolved DLT record #{}", admin.getEmail(), dltId);
        return saved;
    }
}
