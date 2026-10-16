package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.ReviewCreateRequest;
import com.farm.equipmentRental.dto.ReviewResponse;
import com.farm.equipmentRental.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /**
     * Create a new review for a completed booking.
     */
    @PostMapping
    public ResponseEntity<ReviewResponse> createReview(@Valid @RequestBody ReviewCreateRequest request) {
        ReviewResponse response = reviewService.createReview(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Retrieve all reviews submitted for a specific equipment.
     */
    @GetMapping("/equipment/{equipmentId}")
    public ResponseEntity<List<ReviewResponse>> getReviewsByEquipment(@PathVariable Long equipmentId) {
        List<ReviewResponse> reviews = reviewService.getReviewsByEquipment(equipmentId);
        return ResponseEntity.ok(reviews);
    }

    /**
     * Retrieve review by review ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<ReviewResponse> getReviewById(@PathVariable Long id) {
        ReviewResponse response = reviewService.getReviewById(id);
        return ResponseEntity.ok(response);
    }
}
