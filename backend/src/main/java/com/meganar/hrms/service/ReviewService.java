package com.meganar.hrms.service;

import com.meganar.hrms.dto.ReviewDtos.*;
import com.meganar.hrms.entity.Announcement;
import com.meganar.hrms.entity.Employee;
import com.meganar.hrms.entity.PerformanceReview;
import com.meganar.hrms.exception.InvalidOperationException;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.AnnouncementRepository;
import com.meganar.hrms.repository.EmployeeRepository;
import com.meganar.hrms.repository.PerformanceReviewRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Performance reviews and team announcements — both authored by the team lead. */
@Service
public class ReviewService {

    private static final int ANNOUNCEMENT_LIMIT = 100;

    private final PerformanceReviewRepository reviewRepository;
    private final AnnouncementRepository announcementRepository;
    private final EmployeeRepository employeeRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public ReviewService(PerformanceReviewRepository reviewRepository,
                         AnnouncementRepository announcementRepository,
                         EmployeeRepository employeeRepository,
                         CurrentUserService currentUserService,
                         NotificationService notificationService) {
        this.reviewRepository = reviewRepository;
        this.announcementRepository = announcementRepository;
        this.employeeRepository = employeeRepository;
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
    }

    // ---------------------------------------------------------------- reviews

    @Transactional(readOnly = true)
    public List<ReviewResponse> teamReviews(Long managerIdOrNull) {
        Long managerId = resolveManager(managerIdOrNull);
        return reviewRepository.findForTeam(managerId).stream().map(this::toReview).toList();
    }

    @Transactional
    public ReviewResponse createReview(ReviewRequest req) {
        Employee me = currentUserService.requireCurrentEmployee();
        Employee subject = employeeRepository.findById(req.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with id: " + req.getEmployeeId()));

        assertOnMyTeam(me, subject);

        PerformanceReview r = new PerformanceReview();
        r.setEmployee(subject);
        r.setReviewer(me);
        applyReview(r, req);

        PerformanceReview saved = reviewRepository.save(r);
        notificationService.createSystem("Performance review added",
                subject.getFullName() + " — rated " + saved.getRating() + "/5 by " + me.getFullName());
        return toReview(saved);
    }

    @Transactional
    public ReviewResponse updateReview(Long id, ReviewRequest req) {
        PerformanceReview r = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
        applyReview(r, req);
        return toReview(reviewRepository.save(r));
    }

    @Transactional
    public void deleteReview(Long id) {
        PerformanceReview r = reviewRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Review not found with id: " + id));
        reviewRepository.delete(r);
    }

    // ---------------------------------------------------------- announcements

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> announcements() {
        return announcementRepository
                .findAllByOrderByCreatedAtDescAnnouncementIdDesc(PageRequest.of(0, ANNOUNCEMENT_LIMIT))
                .stream().map(this::toAnnouncement).toList();
    }

    @Transactional
    public AnnouncementResponse postAnnouncement(AnnouncementRequest req) {
        if (req.getTitle() == null || req.getTitle().isBlank()) {
            throw new InvalidOperationException("Title is required");
        }
        Employee me = currentUserService.currentEmployee().orElse(null);

        Announcement a = new Announcement();
        a.setTitle(req.getTitle().trim());
        a.setMessage(req.getMessage());
        a.setPostedBy(me);
        a.setPostedByName(me != null ? me.getFullName() : currentUserService.currentEmail());

        Announcement saved = announcementRepository.save(a);

        // Carry the real body across, not just the title, so HR can read the announcement
        // from the Notifications screen without chasing it down.
        String body = saved.getMessage() != null && !saved.getMessage().isBlank()
                ? saved.getMessage()
                : "(no further details)";
        notificationService.createSystem(
                "Announcement: " + saved.getTitle(),
                body + "\n\n— posted by " + saved.getPostedByName());

        return toAnnouncement(saved);
    }

    @Transactional
    public void deleteAnnouncement(Long id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found"));
        announcementRepository.delete(a);
    }

    // -------------------------------------------------------------- internals

    private Long resolveManager(Long requested) {
        if (requested != null
                && (currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR"))) {
            return requested;
        }
        return currentUserService.requireCurrentEmployee().getEmployeeId();
    }

    /** A lead may only review their own team; HR/Admin are exempt. */
    private void assertOnMyTeam(Employee me, Employee subject) {
        if (currentUserService.hasRole("ADMIN") || currentUserService.hasRole("HR")) return;
        if (subject.getManager() == null
                || !me.getEmployeeId().equals(subject.getManager().getEmployeeId())) {
            throw new InvalidOperationException(
                    subject.getFullName() + " is not on your team");
        }
    }

    private void applyReview(PerformanceReview r, ReviewRequest req) {
        r.setRating(req.getRating());
        r.setReviewCycle(req.getReviewCycle());
        r.setComments(req.getComments());
        if (req.getFlagged() != null) r.setFlagged(req.getFlagged());
    }

    private ReviewResponse toReview(PerformanceReview r) {
        Employee e = r.getEmployee();
        ReviewResponse dto = new ReviewResponse();
        dto.setReviewId(r.getReviewId());
        dto.setEmployeeId(e != null ? e.getEmployeeId() : null);
        dto.setEmployeeName(e != null ? e.getFullName() : null);
        dto.setRoleTitle(e != null ? e.getRoleTitle() : null);
        dto.setReviewCycle(r.getReviewCycle());
        dto.setRating(r.getRating());
        dto.setComments(r.getComments());
        dto.setFlagged(r.isFlagged());
        dto.setReviewerName(r.getReviewer() != null ? r.getReviewer().getFullName() : null);
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }

    private AnnouncementResponse toAnnouncement(Announcement a) {
        AnnouncementResponse dto = new AnnouncementResponse();
        dto.setAnnouncementId(a.getAnnouncementId());
        dto.setTitle(a.getTitle());
        dto.setMessage(a.getMessage());
        dto.setPostedByName(a.getPostedByName());
        dto.setCreatedAt(a.getCreatedAt());
        return dto;
    }
}
