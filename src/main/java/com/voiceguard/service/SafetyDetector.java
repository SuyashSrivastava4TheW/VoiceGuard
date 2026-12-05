package com.voiceguard.service;
import com.voiceguard.model.*;import java.util.List;
public interface SafetyDetector{List<Finding> detect(AuditRequest request);}