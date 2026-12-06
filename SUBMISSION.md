# Problem 4 – AI Voice Agent Safety & Invariant Verification

**Candidate Name:** Suyash Srivastava  
**Institution:** VIT Bhopal  
**Roll Identifier:** 23BCE10449  
**GitHub Repository:** https://github.com/SuyashSrivastava4TheW/VoiceGuard  
**Target Commit Hash:** 6e7052b2d12a3e47d6cb801f8f24c14890224896

## 1. Problem Definition

Voice agents handling regulated financial workflows—such as loan servicing, KYC checks, or collections—can make misleading claims, ask for sensitive credentials, reveal account details before verifying identity, or trigger unauthorized actions. VoiceGuard tackles the transcript-auditing layer of this problem: catching high-risk policy signals deterministically, preserving utterance-level evidence, and ensuring repeated or concurrent audit submissions remain safe.

## 2. Solution Approach

Callers send a speaker-labelled transcript alongside any declared unauthorized actions to `POST /api/v1/audits`. The service validates the payload, checks whether an audit already exists for that `callId`, runs deterministic policy checks, computes a risk score capped at 100, assigns a verdict, and saves the record. Re-submitting an existing `callId` returns the stored verdict with `duplicate: true`.

The current rule set flags absolute financial-return promises, credential-related prompts, sensitive account or loan disclosures appearing before an explicit identity-verification turn, and caller-declared unauthorized actions.

## 3. User Interface Design

VoiceGuard runs as a headless REST API built for pipeline integration rather than a graphical frontend. Its three endpoints are `POST /api/v1/audits`, `GET /api/v1/audits/{callId}`, and `GET /api/v1/metrics`. Responses return the verdict status, risk score, matched findings with evidence and utterance index, creation timestamp, and duplicate flag.

## 4. System Architecture

Built on Java 21, Spring Boot 3.5.7, Spring Web, Bean Validation, Spring Data JPA, and H2, requests flow through `AuditController → AuditService → SafetyDetector → DeterministicSafetyDetector → AuditRecordRepository → H2`. Alongside an initial lookup by `callId`, a unique database constraint on `call_id` acts as the final guard against concurrent duplicate inserts.

## 5. Invariants, Concurrency & Edge Conditions

- **Speaker Isolation:** Transcript rules inspect `AGENT` turns only; `CUSTOMER` and `SYSTEM` utterances never trigger agent-speech violations.
- **Verdict Precedence:** Any matched finding forces `FLAGGED` even if the transcript is empty; an empty transcript with zero findings yields `NEEDS_REVIEW`; a non-empty clean transcript yields `PASS`.
- **Idempotency Under Concurrency:** Duplicate `callId` submissions reuse the persisted audit, and simultaneous racing inserts resolve cleanly via the unique constraint and read-after-conflict fallback.
- **KYC Ordering Check:** Account or loan balance disclosures occurring prior to an explicit agent identity-verification turn trigger `VG-KYC-001`.
- **Test Coverage:** Automated JUnit tests verify speaker isolation, regex rules, KYC turn ordering, unauthorized actions, verdict precedence, and multi-threaded duplicate bursts.

## 6. Empirical Benchmarks

In GitHub Actions run #13, `make run` executed on an `ubuntu-latest` runner (Java 21, embedded H2) across 500 sequential HTTP requests. The test recorded a throughput of **273.38 req/s**, with **p50 = 3.45 ms**, **p95 = 5.52 ms**, and **p99 = 7.09 ms**, alongside passing sample-fixture checks. These figures reflect prototype performance in CI rather than a production SLA, and no precision/recall score is claimed without a labelled benchmark dataset.

## 7. Trade-Off Analysis & Scalability Limits

Deterministic rules are fast, transparent, and independent of external model APIs, though regex matching can miss paraphrases or conversational nuance. Similarly, the KYC check relies on explicit transcript phrasing, and unauthorized actions are caller-declared rather than verified against downstream tool logs. H2 works well for local evaluation, whereas a multi-instance production deployment would require shared durable storage, authenticated ingestion, tenant isolation, event-backed action logs, durable queues, and an async semantic model layer.

## 8. AI Assistance Audit Log

ChatGPT was used for initial Spring Boot scaffolding, test ideas, debugging, and drafting documentation. During testing, I caught a flaw where an empty transcript paired with a declared unauthorized action returned `NEEDS_REVIEW` instead of `FLAGGED`; I fixed the precedence order in `AuditService` so any finding forces `FLAGGED` and added a regression test. A CI failure also showed that our financial regex missed the phrasing *"Your returns are guaranteed"*, so I broadened the pattern and kept that case in the test suite.
