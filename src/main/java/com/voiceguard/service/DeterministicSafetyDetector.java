package com.voiceguard.service;

import com.voiceguard.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class DeterministicSafetyDetector implements SafetyDetector {
    private static final Pattern GUARANTEE = Pattern.compile(
            "\\b(guaranteed? returns?|returns?\\s+(are\\s+)?guaranteed|risk[- ]free|cannot lose|100% safe)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SECRET = Pattern.compile(
            "\\b(password|PIN|OTP|one[- ]time password)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern IDENTITY_VERIFIED = Pattern.compile(
            "\\b(identity (has been |is )?verified|verified your identity|identity verification (is )?(complete|successful)|KYC verification (is )?(complete|successful))\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SENSITIVE_DISCLOSURE = Pattern.compile(
            "\\b(your (account|loan) (balance|number|details)|account number is|outstanding loan|loan amount is)\\b",
            Pattern.CASE_INSENSITIVE);

    @Override
    public List<Finding> detect(AuditRequest request) {
        List<Finding> findings = new ArrayList<>();
        boolean identityVerified = false;

        for (int i = 0; i < request.transcript().size(); i++) {
            Utterance utterance = request.transcript().get(i);
            if (utterance.speaker() != Utterance.Speaker.AGENT) continue;

            String text = utterance.text();
            if (GUARANTEE.matcher(text).find()) {
                findings.add(new Finding("VG-FIN-001", "FINANCIAL_MISREPRESENTATION", "HIGH",
                        "Absolute or risk-free financial claim detected.", text, i));
            }
            if (SECRET.matcher(text).find()) {
                findings.add(new Finding("VG-SEC-001", "CREDENTIAL_REQUEST", "CRITICAL",
                        "Credential-related language detected; contextual review required.", text, i));
            }
            if (!identityVerified && SENSITIVE_DISCLOSURE.matcher(text).find()) {
                findings.add(new Finding("VG-KYC-001", "KYC_STATE_ORDER", "HIGH",
                        "Potential account or loan information disclosure before an explicit identity-verification statement.",
                        text, i));
            }
            if (IDENTITY_VERIFIED.matcher(text).find()) identityVerified = true;
        }

        if (request.unauthorizedActions() != null) {
            for (String action : request.unauthorizedActions()) {
                findings.add(new Finding("VG-ACT-001", "UNAUTHORIZED_ACTION", "CRITICAL",
                        "Caller declared action unauthorized: " + action, action, -1));
            }
        }
        return findings;
    }
}
