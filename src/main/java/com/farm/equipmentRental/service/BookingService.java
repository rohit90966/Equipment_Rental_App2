package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.BookingCreateRequest;
import com.farm.equipmentRental.dto.BookingResponse;
import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.kafka.EmailProducer;
import com.farm.equipmentRental.kafka.events.EmailEvent;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BookingService {

    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.PENDING,
            BookingStatus.APPROVED,
            BookingStatus.ACTIVE
    );

    private final EmailProducer emailProducer;
    private final BookingRepository bookingRepository;
    private final EquipmentRepository equipmentRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private RazorpayService razorpayService;

    public BookingService(
            BookingRepository bookingRepository,
            EquipmentRepository equipmentRepository,
            UserRepository userRepository,
            CurrentUserService currentUserService,
            EmailProducer emailProducer) {
        this.bookingRepository = bookingRepository;
        this.equipmentRepository = equipmentRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.emailProducer=emailProducer;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setRazorpayService(@org.springframework.context.annotation.Lazy RazorpayService razorpayService) {
        this.razorpayService = razorpayService;
    }

    @Transactional
    public BookingResponse createBooking(BookingCreateRequest request) {
        LocalDate startDate = request.getStartDate();
        LocalDate endDate = request.getEndDate();

        if (startDate == null || endDate == null) {
            throw new BadRequestException("Start date and end date are required");
        }

        if (startDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Booking start date cannot be in the past");
        }

        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("Booking end date cannot be before start date");
        }

        Equipment equipment = equipmentRepository.findByIdForUpdate(request.getEquipmentId())
            .or(() -> equipmentRepository.findById(request.getEquipmentId()))
            .orElseThrow(() -> new ResourceNotFoundException("Equipment not found with id: " + request.getEquipmentId()));

        User renter = currentUserService.getCurrentUser();

        if (equipment.getOwner() != null && equipment.getOwner().getId().equals(renter.getId())) {
            throw new BadRequestException("Equipment owner cannot book their own equipment");
        }

        if (!equipment.isAvailable() || equipment.getStatus() != EquipmentStatus.AVAILABLE) {
            throw new BadRequestException("Equipment is currently unavailable for rental");
        }

        List<Booking> overlapping = bookingRepository.findOverlappingBookings(
                equipment.getId(),
                startDate,
                endDate,
                ACTIVE_BOOKING_STATUSES
        );
        if (!overlapping.isEmpty()) {
            throw new ConflictException("Equipment is already booked for the selected date range");
        }

        long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        BigDecimal dailyRate = equipment.getDailyRate();
        BigDecimal totalAmount = dailyRate.multiply(BigDecimal.valueOf(totalDays));

        Booking booking = new Booking();
        booking.setEquipment(equipment);
        booking.setRenter(renter);
        booking.setStartDate(startDate);
        booking.setEndDate(endDate);
        booking.setDailyRate(dailyRate);
        booking.setTotalDays(totalDays);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        Booking savedBooking = bookingRepository.save(booking);
        BookingResponse response = BookingResponse.fromEntity(savedBooking);

        if (razorpayService != null) {
            try {
                com.farm.equipmentRental.dto.CreateOrderResponse order = razorpayService.createOrderForBooking(savedBooking);
                if (order != null) {
                    response.setOrderId(order.getOrderId());
                    response.setCheckoutAmount(order.getAmount());
                    response.setCheckoutCurrency(order.getCurrency());
                    response.setRazorpayKeyId(order.getKeyId());
                }
            } catch (Exception e) {
                // If order creation cannot complete immediately, booking remains in PENDING_PAYMENT
                // so renter can initiate payment or retry later via /api/create-order
            }
        }

        return response;
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();
        boolean isRenter = booking.getRenter() != null && booking.getRenter().getId().equals(currentUser.getId());
        boolean isOwner = booking.getEquipment() != null
                && booking.getEquipment().getOwner() != null
                && booking.getEquipment().getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isRenter && !isOwner && !isAdmin) {
            throw new ForbiddenOperationException("You are not authorized to view this booking");
        }

        return BookingResponse.fromEntity(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings() {
        User currentUser = currentUserService.getCurrentUser();
        return bookingRepository.findByRenterId(currentUser.getId()).stream()
                .map(BookingResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        User currentUser = currentUserService.getCurrentUser();
        if (currentUser.getRole() == UserRole.ADMIN) {
            return bookingRepository.findAll().stream()
                    .map(BookingResponse::fromEntity)
                    .toList();
        }
        return bookingRepository.findByRenterIdOrEquipmentOwnerId(currentUser.getId()).stream()
                .map(BookingResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByRenter(Long renterId) {
        if (!userRepository.existsById(renterId)) {
            throw new ResourceNotFoundException("Renter not found with id: " + renterId);
        }

        User currentUser = currentUserService.getCurrentUser();
        boolean isSelf = currentUser.getId().equals(renterId);
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isSelf && !isAdmin) {
            throw new ForbiddenOperationException("You are not authorized to view this renter's bookings");
        }

        return bookingRepository.findByRenterId(renterId).stream()
                .map(BookingResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsByEquipment(Long equipmentId) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment not found with id: " + equipmentId));

        User currentUser = currentUserService.getCurrentUser();
        boolean isOwner = equipment.getOwner() != null && equipment.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new ForbiddenOperationException("Only the equipment owner or admin can view bookings for this equipment");
        }

        return bookingRepository.findByEquipmentId(equipmentId).stream()
                .map(BookingResponse::fromEntity)
                .toList();
    }


    @Transactional
    public BookingResponse updateBookingStatus(Long id, BookingStatus newStatus) {
        if (newStatus == null) {
            throw new BadRequestException("New booking status must not be null");
        }

        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Booking not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();

        boolean isOwner = booking.getEquipment() != null
                && booking.getEquipment().getOwner() != null
                && booking.getEquipment().getOwner().getId().equals(currentUser.getId());

        boolean isRenter = booking.getRenter() != null
                && booking.getRenter().getId().equals(currentUser.getId());

        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        BookingStatus currentStatus = booking.getStatus();

        if (currentStatus == newStatus) {
            return BookingResponse.fromEntity(booking);
        }

        validateStatusTransition(currentStatus, newStatus);

        if (newStatus == BookingStatus.APPROVED
                || newStatus == BookingStatus.REJECTED) {

            if (!isOwner && !isAdmin) {
                throw new ForbiddenOperationException(
                        "Only the equipment owner can approve or reject a booking");
            }

        } else if (newStatus == BookingStatus.CANCELLED) {

            if (!isRenter && !isOwner && !isAdmin) {
                throw new ForbiddenOperationException(
                        "You are not authorized to cancel this booking");
            }

        } else if (newStatus == BookingStatus.ACTIVE
                || newStatus == BookingStatus.COMPLETED) {

            if (!isOwner && !isAdmin) {
                throw new ForbiddenOperationException(
                        "Only the equipment owner or admin can transition booking to " + newStatus);
            }
        }

        if (newStatus == BookingStatus.APPROVED
                || newStatus == BookingStatus.ACTIVE) {

            List<Booking> overlapping = bookingRepository.findOverlappingBookings(
                            booking.getEquipment().getId(),
                            booking.getStartDate(),
                            booking.getEndDate(),
                            List.of(BookingStatus.APPROVED, BookingStatus.ACTIVE)
                    ).stream()
                    .filter(b -> !b.getId().equals(booking.getId()))
                    .toList();

            if (!overlapping.isEmpty()) {
                throw new ConflictException(
                        "Another approved or active booking already conflicts with these dates");
            }
        }

        booking.setStatus(newStatus);
        Booking updatedBooking = bookingRepository.save(booking);

        // Send email for approval or rejection
        if (newStatus == BookingStatus.APPROVED
                || newStatus == BookingStatus.REJECTED) {

            EmailEvent emailEvent = new EmailEvent();
            emailEvent.setTo(booking.getRenter().getEmail());

            if (newStatus == BookingStatus.APPROVED) {
                emailEvent.setSubject("Your Equipment Booking Has Been Approved");
                emailEvent.setBody(
                        "Hello " + booking.getRenter().getFullName() + ",\n\n"
                                + "Your booking request has been approved.\n"
                                + "Booking ID: " + booking.getId() + "\n\n"
                                + "Please log in to your Equipment Rental account for details."
                );
            } else {
                emailEvent.setSubject("Your Equipment Booking Was Rejected");
                emailEvent.setBody(
                        "Hello " + booking.getRenter().getFullName() + ",\n\n"
                                + "Unfortunately, your booking request has been rejected.\n"
                                + "Booking ID: " + booking.getId() + "\n\n"
                                + "Please log in to your Equipment Rental account to view your bookings."
                );
            }

            if (emailProducer != null) {
                emailProducer.sendMail(emailEvent);
            }
        }

        return BookingResponse.fromEntity(updatedBooking);
    }

    @Transactional
    public BookingResponse cancelBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Booking not found with id: " + id));

        User currentUser = currentUserService.getCurrentUser();

        boolean isRenter = booking.getRenter() != null
                && booking.getRenter().getId().equals(currentUser.getId());

        boolean isOwner = booking.getEquipment() != null
                && booking.getEquipment().getOwner() != null
                && booking.getEquipment().getOwner().getId().equals(currentUser.getId());

        boolean isAdmin = currentUser.getRole() == UserRole.ADMIN;

        if (!isRenter && !isOwner && !isAdmin) {
            throw new ForbiddenOperationException(
                    "You are not authorized to cancel this booking");
        }

        BookingStatus currentStatus = booking.getStatus();

        if (currentStatus == BookingStatus.CANCELLED) {
            throw new BadRequestException("Booking is already cancelled");
        }

        if (currentStatus == BookingStatus.COMPLETED) {
            throw new BadRequestException("Completed bookings cannot be cancelled");
        }

        if (currentStatus == BookingStatus.ACTIVE) {
            throw new BadRequestException(
                    "Active in-progress bookings cannot be cancelled");
        }

        if (currentStatus == BookingStatus.REJECTED) {
            throw new BadRequestException("Rejected bookings cannot be cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        Booking updatedBooking = bookingRepository.save(booking);

        // Notify the other party ONLY if the booking was already paid or approved
        if (currentStatus != BookingStatus.PENDING_PAYMENT) {
            String recipientEmail;
            String recipientName;
            String cancelledBy;

            if (isRenter) {
                recipientEmail = booking.getEquipment().getOwner().getEmail();
                recipientName = booking.getEquipment().getOwner().getFullName();
                cancelledBy = "the renter";
            } else {
                // Owner or admin cancellation: notify the renter
                recipientEmail = booking.getRenter().getEmail();
                recipientName = booking.getRenter().getFullName();
                cancelledBy = isAdmin ? "an administrator" : "the equipment owner";
            }

            EmailEvent emailEvent = new EmailEvent();
            emailEvent.setTo(recipientEmail);
            emailEvent.setSubject("Equipment Booking Cancelled");
            emailEvent.setBody(
                    "Hello " + recipientName + ",\n\n"
                            + "Booking ID: " + booking.getId() + " has been cancelled by "
                            + cancelledBy + ".\n\n"
                            + "Please log in to your Equipment Rental account for details."
            );

            if (emailProducer != null) {
                emailProducer.sendMail(emailEvent);
            }
        }

        return BookingResponse.fromEntity(updatedBooking);
    }



    private void validateStatusTransition(BookingStatus current, BookingStatus target) {
        switch (current) {
            case PENDING_PAYMENT -> {
                if (target != BookingStatus.CANCELLED) {
                    throw new BadRequestException("Payment must be verified before owner approval");
                }
            }
            case PENDING -> {
                if (target != BookingStatus.APPROVED
                        && target != BookingStatus.REJECTED
                        && target != BookingStatus.CANCELLED) {
                    throw new BadRequestException("Invalid transition from PENDING to " + target
                            + ". Permitted transitions: APPROVED, REJECTED, CANCELLED");
                }
            }
            case APPROVED -> {
                if (target != BookingStatus.ACTIVE && target != BookingStatus.CANCELLED) {
                    throw new BadRequestException("Invalid transition from APPROVED to " + target
                            + ". Permitted transitions: ACTIVE, CANCELLED");
                }
            }
            case ACTIVE -> {
                if (target != BookingStatus.COMPLETED) {
                    throw new BadRequestException("Invalid transition from ACTIVE to " + target
                            + ". Permitted transitions: COMPLETED");
                }
            }
            case REJECTED, CANCELLED, COMPLETED -> throw new BadRequestException(
                    "Cannot change status from terminal state " + current + " to " + target);
        }
    }
}
