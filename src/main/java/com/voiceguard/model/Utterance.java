package com.voiceguard.model;
import jakarta.validation.constraints.*;
public record Utterance(@NotNull Speaker speaker,@NotBlank @Size(max=4000) String text){public enum Speaker{AGENT,CUSTOMER,SYSTEM}}