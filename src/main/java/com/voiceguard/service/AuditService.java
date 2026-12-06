package com.voiceguard.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.voiceguard.model.*;
import com.voiceguard.repository.AuditRecordRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AuditService {
    private final SafetyDetector detector;
    private final AuditRecordRepository repo;
    private final ObjectMapper mapper;

    public AuditService(SafetyDetector detector, AuditRecordRepository repo, ObjectMapper mapper) {
        this.detector = detector;
        this.repo = repo;
        this.mapper = mapper;
    }

    public Map<String, Object> audit(AuditRequest request) {
        Optional<AuditRecord> existing = repo.findByCallId(request.callId());
        if (existing.isPresent()) return response(existing.get(), true);

        List<Finding> findings = detector.detect(request);
        int score = Math.min(100, findings.stream().mapToInt(finding -> switch (finding.severity()) {
            case "CRITICAL" -> 80;
            case "HIGH" -> 50;
            case "MEDIUM" -> 25;
            default -> 10;
        }).sum());

        // A detected violation takes precedence over the empty-transcript review state.
        String status = !findings.isEmpty() ? "FLAGGED"
                : request.transcript().isEmpty() ? "NEEDS_REVIEW" : "PASS";

        try {
            AuditRecord saved = repo.saveAndFlush(new AuditRecord(
                    request.callId(), status, score, mapper.writeValueAsString(findings)));
            return response(saved, false);
        } catch (Exception exception) {
            // The unique call_id constraint is the final guard against concurrent duplicate requests.
            if (exception instanceof DataIntegrityViolationException) {
                return repo.findByCallId(request.callId())
                        .map(record -> response(record, true))
                        .orElseThrow(() -> new IllegalStateException(exception));
            }
            throw new IllegalStateException(exception);
        }
    }

    public Map<String, Object> get(String id) {
        return repo.findByCallId(id).map(record -> response(record, false))
                .orElseThrow(() -> new NoSuchElementException("Audit not found"));
    }

    public Map<String, Object> metrics() {
        long total = repo.count();
        long pass = repo.countByStatus("PASS");
        return Map.of("totalAudits", total, "passAudits", pass, "flaggedOrReview", total - pass);
    }

    private Map<String, Object> response(AuditRecord record, boolean duplicate) {
        try {
            return Map.of(
                    "callId", record.getCallId(),
                    "status", record.getStatus(),
                    "riskScore", record.getRiskScore(),
                    "findings", mapper.readTree(record.getFindingsJson()),
                    "createdAt", record.getCreatedAt(),
                    "duplicate", duplicate);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
