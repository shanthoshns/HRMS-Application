package com.meganar.hrms.repository;

import com.meganar.hrms.entity.PolicyDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PolicyDocumentRepository extends JpaRepository<PolicyDocument, Long> {

    List<PolicyDocument> findAllByOrderByCreatedAtDescDocumentIdDesc();

    boolean existsByNameIgnoreCase(String name);

    Optional<PolicyDocument> findByShareToken(String shareToken);
}
