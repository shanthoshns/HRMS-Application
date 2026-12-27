package com.meganar.hrms.controller;

import com.meganar.hrms.dto.ReviewDtos.*;
import com.meganar.hrms.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Performance reviews and team announcements. */
@RestController
@RequestMapping("/api/teamlead")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // ---- reviews ----
    @GetMapping("/reviews")
    public ResponseEntity<List<ReviewResponse>> reviews(@RequestParam(required = false) Long managerId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(reviewService.teamReviews(managerId));
    }

    @PostMapping("/reviews")
    public ResponseEntity<ReviewResponse> createReview(@Valid @RequestBody ReviewRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.createReview(req));
    }

    @PutMapping("/reviews/{id}")
    public ResponseEntity<ReviewResponse> updateReview(@PathVariable Long id,
                                                       @Valid @RequestBody ReviewRequest req) {
        return ResponseEntity.ok(reviewService.updateReview(id, req));
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }

    // ---- announcements ----
    @GetMapping("/announcements")
    public ResponseEntity<List<AnnouncementResponse>> announcements() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(reviewService.announcements());
    }

    @PostMapping("/announcements")
    public ResponseEntity<AnnouncementResponse> post(@Valid @RequestBody AnnouncementRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.postAnnouncement(req));
    }

    @DeleteMapping("/announcements/{id}")
    public ResponseEntity<Void> deleteAnnouncement(@PathVariable Long id) {
        reviewService.deleteAnnouncement(id);
        return ResponseEntity.noContent().build();
    }
}
