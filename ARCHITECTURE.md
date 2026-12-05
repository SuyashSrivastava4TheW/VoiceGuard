# Architecture
Transcript + declared actions -> validation -> AuditService (idempotency lookup by callId) -> SafetyDetector -> deterministic policy checks -> findings + weighted score -> H2 persistence -> JSON response/metrics.

## Invariants
1. Transcript-language rules inspect AGENT utterances only.
2. CUSTOMER and SYSTEM speech cannot trigger those rules.
3. Call ID is the idempotency key.
4. Findings preserve evidence and utterance index.
5. Empty transcript is NEEDS_REVIEW, not PASS.

## Limitations
Regex is not semantic understanding. Production requires auth, tenant isolation, encrypted storage, redaction, retention, durable queueing, backpressure, observability, human review and a validated semantic model. This demo accepts transcripts, not audio.