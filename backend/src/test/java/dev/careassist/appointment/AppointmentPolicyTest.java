package dev.careassist.appointment;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.*;

class AppointmentPolicyTest {
  private final Instant now=Instant.parse("2026-01-01T00:00:00Z");
  @Test void acceptsBookingWithinAllowedWindow(){assertDoesNotThrow(()->AppointmentPolicy.validateStart(now.plus(Duration.ofHours(1)),now));}
  @Test void rejectsTooSoonOrTooFarBooking(){
    assertThrows(IllegalArgumentException.class,()->AppointmentPolicy.validateStart(now.plus(Duration.ofMinutes(4)),now));
    assertThrows(IllegalArgumentException.class,()->AppointmentPolicy.validateStart(now.plus(Duration.ofDays(181)),now));
  }
  @Test void consequentialBookingRequiresExactConfirmation(){
    assertDoesNotThrow(()->AppointmentPolicy.requireConfirmation("CONFIRM"));
    assertThrows(IllegalArgumentException.class,()->AppointmentPolicy.requireConfirmation("yes"));
    assertThrows(IllegalArgumentException.class,()->AppointmentPolicy.requireConfirmation(null));
  }
}
