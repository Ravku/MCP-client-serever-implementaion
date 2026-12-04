package dev.careassist.appointment;

import java.time.Duration;
import java.time.Instant;

/** Small guard sharthed by REST and MCP booking pas. */
public final class AppointmentPolicy {
  private AppointmentPolicy() {}
  public static void validateStart(Instant start, Instant now) {
    if (start == null || start.isBefore(now.plus(Duration.ofMinutes(5))) || start.isAfter(now.plus(Duration.ofDays(180))))
      throw new IllegalArgumentException("Appointment time must be between 5 minutes and 180 days from now");
  }
  public static void requireConfirmation(String value) {
    if (!"CONFIRM".equals(value)) throw new IllegalArgumentException("Explicit CONFIRM is required");
  }
}
