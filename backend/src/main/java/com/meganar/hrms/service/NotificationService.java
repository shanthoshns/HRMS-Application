package com.meganar.hrms.service;

import com.meganar.hrms.dto.NotificationResponse;
import com.meganar.hrms.entity.Notification;
import com.meganar.hrms.exception.ResourceNotFoundException;
import com.meganar.hrms.repository.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final int MAX_MESSAGE = 500;
    private static final int DEFAULT_LIMIT = 100;

    private final NotificationRepository notificationRepository;
    private final CurrentUserService currentUserService;

    public NotificationService(NotificationRepository notificationRepository,
                               CurrentUserService currentUserService) {
        this.notificationRepository = notificationRepository;
        this.currentUserService = currentUserService;
    }

    /** Current caller's employee id, or null if it can't be resolved. */
    private Long currentEmployeeId() {
        try {
            return currentUserService.requireCurrentEmployee().getEmployeeId();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Records a system-wide (HR) notification. Other services call this after recruitment
     * events. Runs in the caller's transaction, so the notification is committed together
     * with the change that produced it.
     */
    @Transactional
    public void createSystem(String title, String message) {
        Notification n = new Notification();
        n.setRecipientId(null);
        n.setTitle(truncate(title, 200));
        n.setMessage(truncate(message, MAX_MESSAGE));
        notificationRepository.save(n);
    }

    /**
     * Targeted notification for ONE recipient (by employee id). Unlike createSystem, this is
     * private — only that employee sees it (findVisibleTo matches recipientId = me). Used for
     * things that must not broadcast, e.g. employee requests, which are between the employee
     * and HR only and must never be visible to a team lead.
     */
    /** Targeted notification: only the employee with this id sees it (not a broadcast). */
    public void createFor(Long recipientEmployeeId, String title, String message) {
        if (recipientEmployeeId == null) { createSystem(title, message); return; }
        Notification n = new Notification();
        n.setRecipientId(recipientEmployeeId);
        n.setTitle(truncate(title, 200));
        n.setMessage(truncate(message, MAX_MESSAGE));
        notificationRepository.save(n);
    }

    /** Targeted to several recipients (e.g. every HR person). */
    public void createForEach(java.util.Collection<Long> recipientIds, String title, String message) {
        if (recipientIds == null || recipientIds.isEmpty()) return;
        for (Long id : recipientIds) createFor(id, title, message);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAll() {
        // Everyone (HR/Admin included) sees only broadcasts + notifications addressed to
        // them. Targeted notifications (e.g. "your request was approved", meant for one
        // employee) must NOT appear in another user's list.
        Long me = currentEmployeeId();
        List<Notification> found = (me != null)
                ? notificationRepository.findVisibleTo(me, PageRequest.of(0, DEFAULT_LIMIT))
                : notificationRepository.findAllByOrderByCreatedAtDescNotificationIdDesc(PageRequest.of(0, DEFAULT_LIMIT));
        return found.stream()
                .map(n -> new NotificationResponse(
                        n.getNotificationId(), n.getTitle(), n.getMessage(),
                        n.isRead(), n.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount() {
        Long me = currentEmployeeId();
        return (me != null)
                ? notificationRepository.countUnreadVisibleTo(me)
                : notificationRepository.countByReadFalse();
    }

    @Transactional
    public void markRead(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        n.setRead(true);
        notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead() {
        // Only mark the CALLER's own notifications read — broadcasts + those addressed to
        // them — not everyone else's.
        Long me = currentEmployeeId();
        List<Notification> all = (me != null)
                ? notificationRepository.findVisibleTo(me, PageRequest.of(0, DEFAULT_LIMIT))
                : notificationRepository.findAllByOrderByCreatedAtDescNotificationIdDesc(PageRequest.of(0, DEFAULT_LIMIT));
        all.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(all);
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
