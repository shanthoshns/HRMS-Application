package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findAllByOrderByCreatedAtDescNotificationIdDesc(Pageable pageable);

    long countByReadFalse();

    /** Notifications visible to one employee: personal + broadcasts (Employee module feed). */
    @Query("""
           SELECT n FROM Notification n
           WHERE n.recipientId = :employeeId OR n.recipientId IS NULL
           ORDER BY n.createdAt DESC, n.notificationId DESC
           """)
    List<Notification> findVisibleTo(@Param("employeeId") Long employeeId, Pageable pageable);

    @Query("""
           SELECT COUNT(n) FROM Notification n
           WHERE (n.recipientId = :employeeId OR n.recipientId IS NULL) AND n.read = false
           """)
    long countUnreadVisibleTo(@Param("employeeId") Long employeeId);

}
