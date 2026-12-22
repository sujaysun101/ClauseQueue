package com.clausequeue.matter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditRepository extends JpaRepository<AuditEntry, Long> {

    List<AuditEntry> findByMatterIdOrderByAtAscIdAsc(Long matterId);

    long countByMatterIdAndAction(Long matterId, String action);
}
