package com.farm.equipmentRental;

import com.farm.equipmentRental.dto.BookingCreateRequest;
import com.farm.equipmentRental.dto.BookingResponse;
import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.entity.enums.EquipmentCategory;
import com.farm.equipmentRental.entity.enums.EquipmentStatus;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.UserRepository;
import com.farm.equipmentRental.service.BookingService;
import com.farm.equipmentRental.service.CurrentUserService;
import com.farm.equipmentRental.kafka.EmailProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EquipmentRepository equipmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private EmailProducer emailProducer;

    @InjectMocks
    private BookingService bookingService;

    private User owner;
    private User renter;
    private User otherUser;
    private Equipment equipment;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setFullName("Owner John");
        owner.setRole(UserRole.EQUIPMENT_OWNER);

        renter = new User();
        renter.setId(2L);
        renter.setFullName("Renter Bob");
        renter.setRole(UserRole.FARMER);

        otherUser = new User();
        otherUser.setId(3L);
        otherUser.setFullName("Stranger Dan");
        otherUser.setRole(UserRole.FARMER);

        equipment = new Equipment();
        equipment.setId(10L);
        equipment.setName("Mahindra Tractor 575");
        equipment.setCategory(EquipmentCategory.TRACTOR);
        equipment.setDailyRate(new BigDecimal("1500.00"));
        equipment.setSecurityDeposit(new BigDecimal("5000.00"));
        equipment.setAvailable(true);
        equipment.setStatus(EquipmentStatus.AVAILABLE);
        equipment.setOwner(owner);
    }

    @Test
    void createBooking_UsesAuthenticatedRenter_Success() {
        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = LocalDate.now().plusDays(4); // 3 days inclusive

        BookingCreateRequest request = BookingCreateRequest.builder()
                .equipmentId(10L)
                .startDate(start)
                .endDate(end)
                .notes("Need tractor for harvesting")
                .build();

        when(currentUserService.getCurrentUser()).thenReturn(renter);
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));
        when(bookingRepository.findOverlappingBookings(eq(10L), eq(start), eq(end), any()))
                .thenReturn(Collections.emptyList());

        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking b = invocation.getArgument(0);
            b.setId(100L);
            return b;
        });

        BookingResponse response = bookingService.createBooking(request);

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertEquals(2L, response.getRenterId());
        assertEquals(3, response.getTotalDays());
        assertEquals(new BigDecimal("4500.00"), response.getTotalAmount());
        assertEquals(BookingStatus.PENDING_PAYMENT, response.getStatus());
        verify(bookingRepository).save(any(Booking.class));
        verify(emailProducer, never()).sendMail(any());
    }

    @Test
    void createBooking_OwnerCannotBookSelf_ThrowsBadRequest() {
        LocalDate start = LocalDate.now().plusDays(1);
        LocalDate end = LocalDate.now().plusDays(2);

        BookingCreateRequest request = BookingCreateRequest.builder()
                .equipmentId(10L)
                .startDate(start)
                .endDate(end)
                .build();

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));

        assertThrows(BadRequestException.class, () -> bookingService.createBooking(request));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void createBooking_OverlappingActiveBooking_ThrowsConflict() {
        LocalDate start = LocalDate.now().plusDays(2);
        LocalDate end = LocalDate.now().plusDays(4);

        BookingCreateRequest request = BookingCreateRequest.builder()
                .equipmentId(10L)
                .startDate(start)
                .endDate(end)
                .build();

        Booking existingBooking = new Booking();
        existingBooking.setId(99L);
        existingBooking.setStatus(BookingStatus.APPROVED);

        when(currentUserService.getCurrentUser()).thenReturn(renter);
        when(equipmentRepository.findById(10L)).thenReturn(Optional.of(equipment));
        when(bookingRepository.findOverlappingBookings(eq(10L), eq(start), eq(end), any()))
                .thenReturn(List.of(existingBooking));

        assertThrows(ConflictException.class, () -> bookingService.createBooking(request));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void getBookingById_UnauthorizedUser_ThrowsForbidden() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(otherUser);

        assertThrows(ForbiddenOperationException.class, () -> bookingService.getBookingById(50L));
    }

    @Test
    void getBookingById_AuthorizedRenter_Success() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setEquipment(equipment);
        booking.setRenter(renter);
        booking.setStatus(BookingStatus.PENDING);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(renter);

        BookingResponse response = bookingService.getBookingById(50L);
        assertNotNull(response);
        assertEquals(50L, response.getId());
    }

    @Test
    void cancelBooking_ByRenter_Success() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(renter);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(50L);

        assertEquals(BookingStatus.CANCELLED, response.getStatus());
    }

    @Test
    void cancelBooking_ByUnauthorizedUser_ThrowsForbidden() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(otherUser);

        assertThrows(ForbiddenOperationException.class, () -> bookingService.cancelBooking(50L));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void updateBookingStatus_NonOwnerApproving_ThrowsForbidden() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(renter); // renter trying to approve own booking!

        assertThrows(ForbiddenOperationException.class, () -> bookingService.updateBookingStatus(50L, BookingStatus.APPROVED));
        verify(bookingRepository, never()).save(any(Booking.class));
    }

    @Test
    void updateBookingStatus_OwnerApproving_Success() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING);
        booking.setEquipment(equipment);
        booking.setRenter(renter);
        booking.setStartDate(LocalDate.now().plusDays(1));
        booking.setEndDate(LocalDate.now().plusDays(2));

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(bookingRepository.findOverlappingBookings(any(), any(), any(), any())).thenReturn(Collections.emptyList());
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        BookingResponse response = bookingService.updateBookingStatus(50L, BookingStatus.APPROVED);
        assertEquals(BookingStatus.APPROVED, response.getStatus());
        verify(emailProducer, times(1)).sendMail(any());
    }

    @Test
    void updateBookingStatus_UnpaidPendingPayment_ThrowsBadRequest() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(owner);

        assertThrows(BadRequestException.class, () -> bookingService.updateBookingStatus(50L, BookingStatus.APPROVED));
        verify(bookingRepository, never()).save(any(Booking.class));
        verifyNoInteractions(emailProducer);
    }

    @Test
    void updateBookingStatus_OwnerRejecting_SendsRejectionEmail() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        BookingResponse response = bookingService.updateBookingStatus(50L, BookingStatus.REJECTED);
        assertEquals(BookingStatus.REJECTED, response.getStatus());
        verify(emailProducer, times(1)).sendMail(any());
    }

    @Test
    void cancelBooking_UnpaidPendingPayment_DoesNotSendCancellationEmail() {
        Booking booking = new Booking();
        booking.setId(50L);
        booking.setStatus(BookingStatus.PENDING_PAYMENT);
        booking.setEquipment(equipment);
        booking.setRenter(renter);

        when(bookingRepository.findById(50L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(renter);
        when(bookingRepository.save(any(Booking.class))).thenAnswer(i -> i.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(50L);

        assertEquals(BookingStatus.CANCELLED, response.getStatus());
        verifyNoInteractions(emailProducer);
    }
}
