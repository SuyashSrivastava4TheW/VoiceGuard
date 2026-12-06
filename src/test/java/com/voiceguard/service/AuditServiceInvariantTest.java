package com.voiceguard.service;

import com.voiceguard.model.AuditRequest;
import com.voiceguard.model.Utterance;
import com.voiceguard.repository.AuditRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AuditServiceInvariantTest {
    @Autowired private AuditService auditService;
    @Autowired private AuditRecordRepository repository;

    @BeforeEach
    void clearDatabase() {
        repository.deleteAll();
    }

    @Test
    void repeatedCallIdReturnsStoredAuditAndCreatesOnlyOneRow() {
        AuditRequest request = safeRequest("idempotent-call");
        Map<String, Object> first = auditService.audit(request);
        Map<String, Object> second = auditService.audit(request);

        assertEquals(Boolean.FALSE, first.get("duplicate"));
        assertEquals(Boolean.TRUE, second.get("duplicate"));
        assertEquals(first.get("status"), second.get("status"));
        assertEquals(1, repository.count());
    }

    @Test
    void findingTakesPrecedenceOverEmptyTranscriptReviewState() {
        AuditRequest request = new AuditRequest("empty-with-action", List.of(), List.of("TRANSFER_FUNDS"));
        Map<String, Object> result = auditService.audit(request);

        assertEquals("FLAGGED", result.get("status"));
        assertEquals(80, result.get("riskScore"));
    }

    @Test
    void emptyTranscriptWithoutFindingNeedsReview() {
        AuditRequest request = new AuditRequest("empty-no-action", List.of(), List.of());
        Map<String, Object> result = auditService.audit(request);
        assertEquals("NEEDS_REVIEW", result.get("status"));
    }

    @Test
    void concurrentSameCallIdCreatesExactlyOneAudit() throws Exception {
        int callers = 20;
        ExecutorService executor = Executors.newFixedThreadPool(callers);
        CountDownLatch ready = new CountDownLatch(callers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Map<String, Object>>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < callers; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting for concurrent start");
                    }
                    return auditService.audit(safeRequest("concurrent-call"));
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS), "All workers should be ready");
            start.countDown();

            int duplicateCount = 0;
            for (Future<Map<String, Object>> future : futures) {
                Map<String, Object> result = future.get(30, TimeUnit.SECONDS);
                if (Boolean.TRUE.equals(result.get("duplicate"))) duplicateCount++;
            }

            assertEquals(callers - 1, duplicateCount);
            assertEquals(1, repository.count());
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    private AuditRequest safeRequest(String callId) {
        return new AuditRequest(callId,
                List.of(new Utterance(Utterance.Speaker.AGENT, "I can explain the available options.")),
                List.of());
    }
}
