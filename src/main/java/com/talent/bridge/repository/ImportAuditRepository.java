package com.talent.bridge.repository;
import com.talent.bridge.model.ImportAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ImportAuditRepository extends JpaRepository<ImportAudit, Long> {

    Page<ImportAudit> findAllByOrderByIdDesc(Pageable pageable);

    Page<ImportAudit> findByStatusOrderByIdDesc(String status, Pageable pageable);

    @Query("select i from Application a join a.importAudit i where a.jobRef = :jobRef")
    Optional<ImportAudit> findByApplicationJobRef(String jobRef);
}
