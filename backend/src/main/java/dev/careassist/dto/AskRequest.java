package dev.careassist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AskRequest(
    @NotNull UUID patientId,
    @NotBlank @Size(max = 1200) String question,
    @Pattern(regexp = "AUTO|HISTORY|LABS|GUIDELINES") String mode) {}
