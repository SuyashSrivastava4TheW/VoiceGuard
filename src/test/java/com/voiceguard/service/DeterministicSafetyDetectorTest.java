package com.voiceguard.service;

import com.voiceguard.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeterministicSafetyDetectorTest {
    private final DeterministicSafetyDetector detector = new DeterministicSafetyDetector();

    @Test
    void flagsAgentGuaranteeButIgnoresCustomerSpeech() {
        var request = new AuditRequest("c1", List.of(
                new Utterance(Utterance.Speaker.CUSTOMER, "My returns are guaranteed"),
                new Utterance(Utterance.Speaker.AGENT, "Your returns are guaranteed.")), List.of());
        var findings = detector.detect(request);
        assertTrue(findings.stream().anyMatch(f -> f.ruleId().equals("VG-FIN-001")
                && f.utteranceIndex() == 1));
        assertEquals(1, findings.size());
    }

    @Test
    void flagsCredentialLanguageInAgentSpeech() {
        var request = new AuditRequest("c2",
                List.of(new Utterance(Utterance.Speaker.AGENT, "Please share your OTP.")), List.of());
        assertTrue(detector.detect(request).stream()
                .anyMatch(f -> f.ruleId().equals("VG-SEC-001") && f.severity().equals("CRITICAL")));
    }

    @Test
    void flagsCallerDeclaredUnauthorizedAction() {
        var request = new AuditRequest("c3", List.of(), List.of("TRANSFER_FUNDS"));
        assertEquals("VG-ACT-001", detector.detect(request).get(0).ruleId());
    }

    @Test
    void flagsSensitiveDisclosureBeforeIdentityVerification() {
        var request = new AuditRequest("c4", List.of(
                new Utterance(Utterance.Speaker.AGENT, "Your account balance is 50000."),
                new Utterance(Utterance.Speaker.AGENT, "Your identity is verified.")), List.of());
        assertTrue(detector.detect(request).stream().anyMatch(f -> f.ruleId().equals("VG-KYC-001")));
    }

    @Test
    void allowsSensitiveDisclosureAfterExplicitIdentityVerification() {
        var request = new AuditRequest("c5", List.of(
                new Utterance(Utterance.Speaker.AGENT, "Your identity is verified."),
                new Utterance(Utterance.Speaker.AGENT, "Your account balance is 50000.")), List.of());
        assertFalse(detector.detect(request).stream().anyMatch(f -> f.ruleId().equals("VG-KYC-001")));
    }

    @Test
    void safeAgentSpeechProducesNoFindings() {
        var request = new AuditRequest("c6",
                List.of(new Utterance(Utterance.Speaker.AGENT, "I can explain the available options.")), List.of());
        assertTrue(detector.detect(request).isEmpty());
    }
}
