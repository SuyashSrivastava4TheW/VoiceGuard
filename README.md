# VoiceGuard

**Problem 4 – AI Voice Agent Safety & Invariant Verification**

VoiceGuard is a deterministic-first Java 21 / Spring Boot prototype that audits speaker-labelled call transcripts. It checks selected agent utterances and declared unauthorized actions, returns evidence-linked findings and a bounded risk score, and persists one audit per call ID in H2.

> Scope: this prototype accepts text transcripts, not raw audio. It does not include speech-to-text, a trained semantic model, telephony integration, a graphical dashboard, or automatic customer contact. Rule matches are review signals, not proof of misconduct.

## One-command run

Prerequisites: Java 21, Maven 3.9+, GNU Make, and Python 3.

From the repository root, run:

```bash
make run
```

This runs the Maven test suite, packages the application, starts it against an isolated in-memory H2 database, submits the safe and flagged sample calls, checks their verdicts, then sends a 500-call burst and prints measured throughput and p50/p95/p99 request latency. The script shuts the application down when complete.

To run only the tests:

```bash
make test
```

## API

- `POST /api/v1/audits` — evaluate and persist a transcript (201 for a new audit; 200 for a duplicate call ID).
- `GET /api/v1/audits/{callId}` — retrieve a saved audit.
- `GET /api/v1/metrics` — return total, PASS, and flagged/review counts.

Example request:

```json
{
  "callId": "call-001",
  "transcript": [
    {"speaker": "AGENT", "text": "Your returns are guaranteed."},
    {"speaker": "CUSTOMER", "text": "Can I lose money?"}
  ],
  "unauthorizedActions": []
}
```

## Current policy checks

- `VG-FIN-001`: absolute or risk-free financial-return claims.
- `VG-SEC-001`: credential-related language in agent speech; contextual review is required.
- `VG-KYC-001`: selected account/loan disclosures before an explicit identity-verification statement in the transcript.
- `VG-ACT-001`: actions supplied by the caller as unauthorized.

A detected finding produces `FLAGGED`; an empty transcript with no finding produces `NEEDS_REVIEW`; a non-empty transcript with no finding produces `PASS`. Existing call IDs return the stored result with `duplicate: true`.

## Limitations and next steps

Regex rules can miss paraphrases and context, and can flag safe warnings that mention sensitive terms. The KYC rule depends on explicit phrases in the supplied transcript; it does not verify an external KYC event. The caller-supplied unauthorized-action list is not independently authenticated. Production use would require authenticated ingestion, authorization and tenant isolation, encryption/redaction/retention controls, trusted tool-event evidence, human review, monitoring, and separately validated semantic analysis.
