# Architecture

`speaker-labelled transcript + declared actions`
→ request validation
→ `AuditService` idempotency lookup by `callId`
→ `SafetyDetector` deterministic rules
→ findings + bounded weighted risk score + verdict
→ H2 persistence
→ JSON response / metrics.

## Components

- `AuditController`: REST endpoints and request validation.
- `AuditService`: idempotency, rule orchestration, risk scoring, verdict selection and persistence.
- `SafetyDetector`: replaceable detection strategy.
- `DeterministicSafetyDetector`: selected financial, credential, KYC state-order and caller-declared action checks.
- `AuditRecordRepository` / `AuditRecord`: H2 persistence with a unique constraint on `call_id`.

## Invariants

1. Transcript-language rules inspect AGENT utterances only.
2. CUSTOMER and SYSTEM utterances do not trigger agent-language rules.
3. A detected finding always produces `FLAGGED`, including when the transcript is empty and an unauthorized action is supplied.
4. An empty transcript with no finding produces `NEEDS_REVIEW`, never `PASS`.
5. A non-empty transcript with no finding produces `PASS`.
6. `callId` is the idempotency key; a database unique constraint is the final guard against concurrent duplicate inserts.
7. Findings preserve evidence and utterance index; action findings use index -1.

## KYC state-order assumption

The prototype flags selected account/loan disclosure phrases until it sees an explicit identity-verification phrase earlier in the AGENT transcript. This is only a transcript-level heuristic. It does not prove that identity verification actually happened, and it may miss paraphrases or misunderstand context.

## Limitations

Regex is not semantic understanding. The unauthorized-action list is caller-declared, not independently verified. Production requires authentication, tenant isolation, encryption, redaction, retention, trusted tool-event integration, durable queueing, backpressure, observability, human review and validated semantic analysis. This demo accepts transcripts, not audio.
