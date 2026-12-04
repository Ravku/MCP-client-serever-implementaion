package dev.careassist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record HoldRequest(
    @NotNull UUID patientId,
    @NotBlank @Size(max = 120) String clinician,
    @NotBlank @Size(max = 80) String specialty,
    @NotNull Instant startsAt) {}
