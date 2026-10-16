package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.BookingCreateRequest;
import com.farm.equipmentRental.dto.BookingResponse;
import com.farm.equipmentRental.dto.BookingStatusUpdateRequest;
import com.farm.equipmentRental.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /**
     * Create a new booking reservation.
     * Renter is assigned from the currently authenticated user.
     */
    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingCreateRequest request) {
        BookingResponse response = bookingService.createBooking(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieve bookings created by the currently authenticated renter.
     */
    @GetMapping("/my-bookings")
    public ResponseEntity<List<BookingResponse>> getMyBookings() {
        List<BookingResponse> bookings = bookingService.getMyBookings();
        return ResponseEntity.ok(bookings);
    }

    /**
     * Retrieve booking by booking ID.
     * Authorized only for the renter, the equipment owner, or an administrator.
     */
    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> getBookingById(@PathVariable Long id) {
        BookingResponse response = bookingService.getBookingById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve all bookings accessible to the authenticated user.
     * Administrators view all; regular users view bookings they are party to.
     */
    @GetMapping
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        List<BookingResponse> bookings = bookingService.getAllBookings();
        return ResponseEntity.ok(bookings);
    }

    /**
     * Retrieve bookings made by a specific renter ID.
     * Authorized only for the renter themselves or an administrator.
     */
    @GetMapping("/renter/{renterId}")
    public ResponseEntity<List<BookingResponse>> getBookingsByRenter(@PathVariable Long renterId) {
        List<BookingResponse> bookings = bookingService.getBookingsByRenter(renterId);
        return ResponseEntity.ok(bookings);
    }

    /**
     * Retrieve bookings for a specific equipment ID.
     * Authorized only for the equipment owner or an administrator.
     */
    @GetMapping("/equipment/{equipmentId}")
    public ResponseEntity<List<BookingResponse>> getBookingsByEquipment(@PathVariable Long equipmentId) {
        List<BookingResponse> bookings = bookingService.getBookingsByEquipment(equipmentId);
        return ResponseEntity.ok(bookings);
    }

    /**
     * Update booking status according to valid business workflow transitions.
     * Status updates are restricted to authorized actors (e.g. owners approve/reject).
     */
//    @PutMapping("/{id}/status")
//    public ResponseEntity<BookingResponse> updateBookingStatus(
//            @PathVariable Long id,
//            @Valid @RequestBody(required = false) BookingStatusUpdateRequest request,
//            @RequestParam(value = "status", required = false) com.farm.equipmentRental.entity.BookingStatus statusParam) {
//        com.farm.equipmentRental.entity.BookingStatus targetStatus =
//                (request != null && request.getStatus() != null) ? request.getStatus() : statusParam;
//        if (targetStatus == null) {
//            throw new com.farm.equipmentRental.exception.BadRequestException("Status must be provided in request body or as a query parameter.");
//        }
//        BookingResponse response = bookingService.updateBookingStatus(id, targetStatus);
//        return ResponseEntity.ok(response);
//    }

    /**
     * Cancel an active or pending booking.
     * Only the renter, the equipment owner, or an administrator can cancel.
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(@PathVariable Long id) {
        BookingResponse response = bookingService.cancelBooking(id);
        return ResponseEntity.ok(response);
    }
}
