package com.farm.equipmentRental;

import com.farm.equipmentRental.dto.ReviewCreateRequest;
import com.farm.equipmentRental.dto.ReviewResponse;
import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.Equipment;
import com.farm.equipmentRental.entity.Review;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.ReviewRepository;
import com.farm.equipmentRental.service.CurrentUserService;
import com.farm.equipmentRental.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewRepository reviewRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private EquipmentRepository equipmentRepository;

    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private ReviewService reviewService;

    private User renter;
    private User otherUser;
    private Equipment equipment;
    private Booking booking;

    @BeforeEach
    void setUp() {
        renter = new User();
        renter.setId(10L);
        renter.setFullName("Renter Alice");

        otherUser = new User();
        otherUser.setId(20L);
        otherUser.setFullName("Random User");

        equipment = new Equipment();
        equipment.setId(100L);
        equipment.setName("Harvester 2000");

        booking = new Booking();
        booking.setId(500L);
        booking.setEquipment(equipment);
        booking.setRenter(renter);
        booking.setStatus(BookingStatus.COMPLETED);
    }

    @Test
    void createReview_UsesAuthenticatedRenter_Success() {
        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .bookingId(500L)
                .rating(5)
                .comment("Excellent equipment condition!")
                .build();

        when(bookingRepository.findById(500L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(renter);
        when(reviewRepository.existsByBookingId(500L)).thenReturn(false);
        when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> {
            Review r = invocation.getArgument(0);
            r.setId(1L);
            return r;
        });

        ReviewResponse response = reviewService.createReview(request);

        assertNotNull(response);
        assertEquals(5, response.getRating());
        assertEquals("Excellent equipment condition!", response.getComment());
        verify(reviewRepository).save(any(Review.class));
    }

    @Test
    void createReview_NonCompletedBooking_ThrowsBadRequest() {
        booking.setStatus(BookingStatus.ACTIVE);

        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .bookingId(500L)
                .rating(5)
                .build();

        when(bookingRepository.findById(500L)).thenReturn(Optional.of(booking));

        assertThrows(BadRequestException.class, () -> reviewService.createReview(request));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void createReview_NonRenter_ThrowsForbidden() {
        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .bookingId(500L)
                .rating(4)
                .build();

        when(bookingRepository.findById(500L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(otherUser);

        assertThrows(ForbiddenOperationException.class, () -> reviewService.createReview(request));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void createReview_DuplicateReview_ThrowsConflict() {
        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .bookingId(500L)
                .rating(4)
                .build();

        when(bookingRepository.findById(500L)).thenReturn(Optional.of(booking));
        when(currentUserService.getCurrentUser()).thenReturn(renter);
        when(reviewRepository.existsByBookingId(500L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> reviewService.createReview(request));
        verify(reviewRepository, never()).save(any(Review.class));
    }

    @Test
    void createReview_InvalidRating_ThrowsBadRequest() {
        ReviewCreateRequest request = ReviewCreateRequest.builder()
                .bookingId(500L)
                .rating(6) // invalid: > 5
                .build();

        assertThrows(BadRequestException.class, () -> reviewService.createReview(request));
    }
}
