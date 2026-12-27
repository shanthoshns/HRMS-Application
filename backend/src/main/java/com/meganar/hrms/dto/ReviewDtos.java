package com.meganar.hrms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/** Performance review request/response shapes. */
public final class ReviewDtos {

    private ReviewDtos() {
    }

    public static class ReviewRequest {
        @NotNull(message = "Employee is required")
        private Long employeeId;

        @NotNull(message = "Rating is required")
        @Min(value = 1, message = "Rating must be between 1 and 5")
        @Max(value = 5, message = "Rating must be between 1 and 5")
        private Integer rating;

        private String reviewCycle;
        private String comments;
        private Boolean flagged;

        public Long getEmployeeId() { return employeeId; }
        public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
        public Integer getRating() { return rating; }
        public void setRating(Integer rating) { this.rating = rating; }
        public String getReviewCycle() { return reviewCycle; }
        public void setReviewCycle(String reviewCycle) { this.reviewCycle = reviewCycle; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
        public Boolean getFlagged() { return flagged; }
        public void setFlagged(Boolean flagged) { this.flagged = flagged; }
    }

    public static class ReviewResponse {
        private Long reviewId;
        private Long employeeId;
        private String employeeName;
        private String roleTitle;
        private String reviewCycle;
        private int rating;
        private String comments;
        private boolean flagged;
        private String reviewerName;
        private LocalDateTime createdAt;

        public Long getReviewId() { return reviewId; }
        public void setReviewId(Long reviewId) { this.reviewId = reviewId; }
        public Long getEmployeeId() { return employeeId; }
        public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
        public String getEmployeeName() { return employeeName; }
        public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
        public String getRoleTitle() { return roleTitle; }
        public void setRoleTitle(String roleTitle) { this.roleTitle = roleTitle; }
        public String getReviewCycle() { return reviewCycle; }
        public void setReviewCycle(String reviewCycle) { this.reviewCycle = reviewCycle; }
        public int getRating() { return rating; }
        public void setRating(int rating) { this.rating = rating; }
        public String getComments() { return comments; }
        public void setComments(String comments) { this.comments = comments; }
        public boolean isFlagged() { return flagged; }
        public void setFlagged(boolean flagged) { this.flagged = flagged; }
        public String getReviewerName() { return reviewerName; }
        public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class AnnouncementRequest {
        @NotNull(message = "Title is required")
        private String title;
        private String message;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public static class AnnouncementResponse {
        private Long announcementId;
        private String title;
        private String message;
        private String postedByName;
        private LocalDateTime createdAt;

        public Long getAnnouncementId() { return announcementId; }
        public void setAnnouncementId(Long announcementId) { this.announcementId = announcementId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getPostedByName() { return postedByName; }
        public void setPostedByName(String postedByName) { this.postedByName = postedByName; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
