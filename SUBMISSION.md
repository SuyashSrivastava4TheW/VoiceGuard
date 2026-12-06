# Problem 4 – AI Voice Agent Safety & Invariant Verification

**Candidate Name:** Suyash Srivastava  
**Institution:** VIT Bhopal  
**Roll Identifier:** To be supplied by candidate  
**GitHub Repository:** https://github.com/SuyashSrivastava4TheW/VoiceGuard  
**Implementation Commit:** 6e7052b2d12a3e47d6cb801f8f24c14890224896 (source, tests and one-command evaluation runner).

## 1. Problem Definition

Voice agents used in regulated financial workflows can produce misleading statements, request credentials, disclose sensitive information before verification, or initiate unauthorized actions. VoiceGuard addresses the transcript-auditing part of this problem: detect selected policy signals, preserve evidence, and make repeated audit submissions safe.

## 2. Solution Approach

A caller submits a speaker-labelled transcript and any declared unauthorized actions to `POST /api/v1/audits`. The service validates the request, checks the call ID for an existing audit, evaluates deterministic rules, computes a risk score capped at 100, assigns a verdict, and persists the result. A repeated call ID returns the stored verdict with `duplicate: true`.

The prototype includes checks for absolute financial-return claims, credential-related language, selected account/loan disclosures before an explicit identity-verification phrase, and caller-declared unauthorized actions.

## 3. User Interface Design

The current interface is a headless REST API rather than a graphical UI. The primary operations are `POST /api/v1/audits`, `GET /api/v1/audits/{callId}`, and `GET /api/v1/metrics`. Responses expose status, risk score, structured findings, evidence, utterance index, creation time and duplicate status.

## 4. System Architecture

Java 21, Spring Boot 3.5.7, Spring Web, Bean Validation, Spring Data JPA and H2 are used. The flow is AuditController → AuditService → SafetyDetector → DeterministicSafetyDetector → AuditRecordRepository → H2. A unique database constraint on `call_id` complements the initial idempotency lookup and handles concurrent insert collisions.

## 5. Invariants, Concurrency & Edge Conditions

- Only AGENT utterances are evaluated by transcript-language rules; CUSTOMER and SYSTEM utterances do not trigger those rules.
- Any detected finding takes precedence and produces `FLAGGED`; an empty transcript without findings produces `NEEDS_REVIEW`; a non-empty transcript without findings produces `PASS`.
- Repeated call IDs reuse the stored result. Concurrent collisions are resolved by the unique database constraint and read-after-conflict path.
- The KYC state-order heuristic flags selected account/loan disclosure phrases before an explicit identity-verification phrase.
- Unit and service-level tests cover speaker isolation, financial and credential patterns, KYC phrase ordering, unauthorized actions, verdict precedence, idempotency and concurrent duplicate submissions.

## 6. Empirical Benchmarks

GitHub Actions run #13 executed `make run` on an ubuntu-latest runner with Java 21, H2 in-memory storage and 500 sequential HTTP requests. Measured throughput was 273.38 requests/second; p50 latency was 3.45 ms, p95 was 5.52 ms, and p99 was 7.09 ms. The run also passed the two sample verdict checks. These are environment-specific prototype measurements, not a production capacity claim. No accuracy or precision/recall percentage is claimed because no independently labelled evaluation corpus was supplied.

## 7. Trade-Off Analysis & Scalability Limits

Deterministic rules are explainable, inexpensive to execute and do not require an external model API. Their limitation is semantic coverage: paraphrases, negation and context can cause false negatives or false positives. The KYC rule relies on explicit transcript phrases; caller-declared actions are not independently authenticated. H2 is suitable for a local demonstration, not a multi-instance production deployment. Production would need durable shared storage, authenticated ingestion, tenant isolation, event-backed action verification, queueing, observability, human escalation and validated semantic review.

## 8. AI Assistance Audit Log

ChatGPT assisted with project scaffolding, implementation suggestions, test design, debugging and documentation. During review, the verdict expression was found to classify an empty transcript with a declared unauthorized action as `NEEDS_REVIEW` even though a finding existed. The logic was corrected so any finding produces `FLAGGED`, and a regression test was added. A CI test also exposed a financial-phrase pattern that did not match “Your returns are guaranteed”; the detector pattern was expanded and the case retained in the test suite. All benchmark values must be taken from the actual `make run` output; none are fabricated here.
