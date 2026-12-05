package com.voiceguard.repository;
import com.voiceguard.model.AuditRecord;import org.springframework.data.jpa.repository.JpaRepository;import java.util.Optional;
public interface AuditRecordRepository extends JpaRepository<AuditRecord,Long>{Optional<AuditRecord> findByCallId(String callId);long countByStatus(String status);}