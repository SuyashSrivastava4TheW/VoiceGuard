package com.voiceguard.model;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.List;
public record AuditRequest(@NotBlank @Size(max=120) String callId,@NotNull @Size(max=5000) List<@Valid Utterance> transcript,@Size(max=1000) List<@NotBlank String> unauthorizedActions){}