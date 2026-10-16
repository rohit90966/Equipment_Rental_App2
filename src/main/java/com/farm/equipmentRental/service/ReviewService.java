package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.ReviewCreateRequest;
import com.farm.equipmentRental.dto.ReviewResponse;
import com.farm.equipmentRental.entity.Booking;
import com.farm.equipmentRental.entity.Review;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.BookingStatus;
import com.farm.equipmentRental.exception.BadRequestException;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.BookingRepository;
import com.farm.equipmentRental.repository.EquipmentRepository;
import com.farm.equipmentRental.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BookingRepository bookingRepository;
    private final EquipmentRepository equipmentRepository;
    private final CurrentUserService currentUserService;

    public ReviewService(
            ReviewRepository reviewRepository,
            BookingRepository bookingRepository,
            EquipmentRepository equipmentRepository,
            CurrentUserService currentUserService) {
        this.reviewRepository = reviewRepository;
        this.bookingRepository = bookingRepository;
        this.equipmentRepository = equipmentRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public ReviewResponse createReview(ReviewCreateRequest request) {
        if (request.getRating() == null || request.getRating() < 1 || request.getRating() > 5) {
            throw new BadRequestException("Rating must be an integer between 1 and 5");
        }

        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + request.getBookingId()));

        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BadRequestException("Reviews can only be submitted for completed bookings. Current booking status is " + booking.getStatus());
        }

        User reviewer = currentUserService.getCurrentUser();

        if (booking.getRenter() != null && !booking.getRenter().getId().equals(reviewer.getId())) {
            throw new ForbiddenOperationException("Only the renter who completed this booking can submit a review");
        }

        if (reviewRepository.existsByBookingId(booking.getId())) {
            throw new ConflictException("A review has already been submitted for booking id: " + booking.getId());
        }

        Review review = new Review();
        review.setBooking(booking);
        review.setEquipment(booking.getEquipment());
        review.setReviewer(reviewer);
        review.setRating(request.getRating());
        review.setComment(request.getComment() != null ? request.getComment().trim() : null);

        Review saved = reviewRepository.save(review);
        return ReviewResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getReviewsByEquipment(Long equipmentId) {
        if (!equipmentRepository.existsById(equipmentId)) {
            throw new ResourceNotFoundException("Equipment not found with id: " + equipmentId);
        }
        return reviewRepository.findByEquipmentId(equipmentId).stream()
                .map(ReviewResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReviewResponse getReviewById(Long id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
        return ReviewResponse.fromEntity(review);
    }
}
