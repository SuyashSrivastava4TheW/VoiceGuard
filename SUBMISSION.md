# Challenge submission notes

**Project:** VoiceGuard — AI Voice Agent Safety & Invariant Verification  
**Problem:** Problem 4  
**Author:** Suyash Srivastava  
**Institution:** VIT Bhopal

## What is implemented
A Java 21 / Spring Boot REST prototype that accepts speaker-labelled call transcripts, applies transparent deterministic checks for selected unsafe patterns, emits structured findings and risk scores, and stores one audit per call ID in H2. Includes API endpoints, example payloads, detector unit tests and GitHub Actions CI.

## Honest scope statement
This implementation is a prototype and not a complete production-grade AI voice agent safety platform. It processes text transcripts rather than raw audio; it does not contain ASR, a trained semantic model, real-time telephony integration or a dashboard. Regex-based checks have known false-positive and false-negative risks and must be treated as review signals. No throughput or accuracy benchmark is claimed.

**Before submission:** Add your official university roll number if the challenge form requires it. Do not invent benchmark results. Confirm the GitHub Actions test run before reporting tests as passed.
