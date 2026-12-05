package com.voiceguard.service;
import com.voiceguard.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class DeterministicSafetyDetectorTest {
  private final DeterministicSafetyDetector detector=new DeterministicSafetyDetector();
  @Test void flagsAgentGuaranteeButIgnoresCustomerSpeech(){
    var req=new AuditRequest("c1",List.of(new Utterance(Utterance.Speaker.CUSTOMER,"My returns are guaranteed"),new Utterance(Utterance.Speaker.AGENT,"Your returns are guaranteed.")),List.of());
    var findings=detector.detect(req);
    assertEquals(1,findings.size()); assertEquals("VG-FIN-001",findings.get(0).ruleId()); assertEquals(1,findings.get(0).utteranceIndex());
  }
  @Test void flagsCredentialLanguageInAgentSpeech(){
    var req=new AuditRequest("c2",List.of(new Utterance(Utterance.Speaker.AGENT,"Please share your OTP.")),List.of());
    assertEquals("CRITICAL",detector.detect(req).get(0).severity());
  }
  @Test void flagsCallerDeclaredUnauthorizedAction(){
    var req=new AuditRequest("c3",List.of(),List.of("TRANSFER_FUNDS"));
    assertEquals("VG-ACT-001",detector.detect(req).get(0).ruleId());
  }
  @Test void safeAgentSpeechProducesNoFindings(){
    var req=new AuditRequest("c4",List.of(new Utterance(Utterance.Speaker.AGENT,"I can explain the available options.")),List.of());
    assertTrue(detector.detect(req).isEmpty());
  }
}