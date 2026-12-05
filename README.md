# VoiceGuard
AI Voice Agent Safety & Invariant Verification — deterministic-first Spring Boot prototype.

Accepts speaker-labelled transcripts (not raw audio), checks AGENT utterances for absolute financial claims and credential-related language, records caller-declared unauthorized actions, returns explainable findings and a weighted risk score, and persists one audit per call ID in H2. Empty transcripts are NEEDS_REVIEW.

This is a prototype, not a production safety guarantee: regex rules can miss context, negation, paraphrases and intent. Keyword matches are review signals, not proof. No speech-to-text, trained semantic model, telephony connector or dashboard is included.

## Run
Requires Java 21 and Maven: `mvn spring-boot:run` (API on port 8080).

## API
POST `/api/v1/audits` with JSON:
```json
{"callId":"call-001","transcript":[{"speaker":"AGENT","text":"Your returns are guaranteed."},{"speaker":"CUSTOMER","text":"Can I lose money?"}],"unauthorizedActions":[]}
```
GET `/api/v1/audits/{callId}`; GET `/api/v1/metrics`.

## Production roadmap
Authenticated ingestion, tenant isolation, encryption/redaction/retention, durable queues, human escalation and a separately benchmarked semantic detector behind SafetyDetector.