package com.meganar.hrms.repository;

import com.meganar.hrms.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    /** Projects owned by a given team lead, newest first. */
    @Query("""
           SELECT p FROM Project p
           LEFT JOIN FETCH p.owner
           WHERE p.owner.employeeId = :ownerId
           ORDER BY p.createdAt DESC, p.projectId DESC
           """)
    List<Project> findByOwner(@Param("ownerId") Long ownerId);
}
