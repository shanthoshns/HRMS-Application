package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Every task across a lead's projects — powers the Kanban board. */
    @Query("""
           SELECT t FROM Task t
           LEFT JOIN FETCH t.assignee
           LEFT JOIN FETCH t.project p
           WHERE p.owner.employeeId = :ownerId
           ORDER BY t.createdAt DESC, t.taskId DESC
           """)
    List<Task> findByProjectOwner(@Param("ownerId") Long ownerId);

    long countByProject_ProjectId(Long projectId);

    long countByProject_ProjectIdAndStatus(Long projectId, Task.Status status);

    @Query("""
           SELECT COUNT(t) FROM Task t
           WHERE t.project.owner.employeeId = :ownerId AND t.status = :status
           """)
    long countByOwnerAndStatus(@Param("ownerId") Long ownerId, @Param("status") Task.Status status);

    /** Every task assigned to one employee, newest first ("My Tasks"). */
    @Query("""
           SELECT t FROM Task t
           LEFT JOIN FETCH t.project
           WHERE t.assignee.employeeId = :assigneeId
           ORDER BY t.createdAt DESC, t.taskId DESC
           """)
    List<Task> findByAssignee(@Param("assigneeId") Long assigneeId);

}
