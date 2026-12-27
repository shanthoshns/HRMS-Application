package com.meganar.hrms.repository;

import com.meganar.hrms.entity.TeamMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TeamMessageRepository extends JpaRepository<TeamMessage, Long> {

    /** Newest-first messages for a given team (by the lead's employee id). */
    List<TeamMessage> findByManagerIdOrderByCreatedAtDesc(Long managerId);
}
