package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.BookingResponse;
import com.farm.equipmentRental.dto.EquipmentResponse;
import com.farm.equipmentRental.dto.UserResponse;
import com.farm.equipmentRental.entity.DltRecord;
import com.farm.equipmentRental.entity.DltRecord.DltStatus;
import com.farm.equipmentRental.entity.OperationalEvent;
import com.farm.equipmentRental.entity.OperationalEvent.Severity;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.service.AdminService;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Admin-only REST endpoints.
 * All routes are under /api/admin/** which is restricted to ROLE_ADMIN
 * in SecurityConfig via .requestMatchers("/api/admin/**").hasRole("ADMIN").
 *
 * No additional method-level @PreAuthorize is required since SecurityConfig handles it,
 * but the AdminService performs additional ownership/self-modification checks.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // ─── Dashboard Stats ───────────────────────────────────────────────────

    /**
     * GET /api/admin/stats
     * Returns real-time platform metrics: user counts by role, booking counts by status,
     * equipment counts, operational error counts, DLT queue size.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    // ─── User Management ───────────────────────────────────────────────────

    /**
     * GET /api/admin/users?search=&role=&page=0&size=20
     */
    @GetMapping("/users")
    public ResponseEntity<Page<UserResponse>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getUsers(search, role, page, size));
    }

    /**
     * PUT /api/admin/users/{id}/enable — Enable a user account.
     */
    @PutMapping("/users/{id}/enable")
    public ResponseEntity<UserResponse> enableUser(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.setUserEnabled(id, true));
    }

    /**
     * PUT /api/admin/users/{id}/disable — Disable a user account (soft deactivation).
     */
    @PutMapping("/users/{id}/disable")
    public ResponseEntity<UserResponse> disableUser(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.setUserEnabled(id, false));
    }

    /**
     * PUT /api/admin/users/{id}/role?newRole=EQUIPMENT_OWNER
     * Restricted to FARMER and EQUIPMENT_OWNER roles only. ADMIN can only be set via database.
     */
    @PutMapping("/users/{id}/role")
    public ResponseEntity<UserResponse> setUserRole(
            @PathVariable Long id,
            @RequestParam UserRole newRole) {
        return ResponseEntity.ok(adminService.setUserRole(id, newRole));
    }

    // ─── Equipment Management ──────────────────────────────────────────────

    /**
     * GET /api/admin/equipment?page=0&size=20
     */
    @GetMapping("/equipment")
    public ResponseEntity<Page<EquipmentResponse>> getEquipment(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean available,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getEquipment(category, available, page, size));
    }

    // ─── Booking Management ────────────────────────────────────────────────

    /**
     * GET /api/admin/bookings?status=PENDING&page=0&size=20
     */
    @GetMapping("/bookings")
    public ResponseEntity<Page<BookingResponse>> getBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getBookings(status, page, size));
    }

    // ─── Operational Event Log ─────────────────────────────────────────────

    /**
     * GET /api/admin/events?severity=ERROR&component=EmailConsumer&from=...&to=...&search=...&page=0&size=20
     */
    @GetMapping("/events")
    public ResponseEntity<Page<OperationalEvent>> getOperationalEvents(
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) String component,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getOperationalEvents(severity, component, from, to, search, page, size));
    }

    // ─── Kafka DLT Management ──────────────────────────────────────────────

    /**
     * GET /api/admin/kafka/dlt?status=PENDING&page=0&size=20
     */
    @GetMapping("/kafka/dlt")
    public ResponseEntity<Page<DltRecord>> getDltRecords(
            @RequestParam(required = false) DltStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getDltRecords(status, page, size));
    }

    /**
     * POST /api/admin/kafka/dlt/{id}/replay
     * Marks the DLT record as replayed. Because raw payloads are not stored (for security),
     * re-sending the exact original message requires broker-level access.
     * This endpoint records the admin intent and prevents duplicate replay attempts.
     */
    @PostMapping("/kafka/dlt/{id}/replay")
    public ResponseEntity<DltRecord> replayDltRecord(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.replayDltRecord(id));
    }

    /**
     * POST /api/admin/kafka/dlt/{id}/resolve
     * Marks a DLT record as manually resolved with an optional admin note.
     */
    @PostMapping("/kafka/dlt/{id}/resolve")
    public ResponseEntity<DltRecord> resolveDltRecord(
            @PathVariable Long id,
            @RequestParam(required = false) String note) {
        return ResponseEntity.ok(adminService.resolveDltRecord(id, note));
    }
}
