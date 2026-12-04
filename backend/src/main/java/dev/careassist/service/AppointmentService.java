package dev.careassist.service;

import com.fasterxml.jackson.core.type.TypeReference;
import dev.careassist.dto.HoldRequest;
import dev.careassist.mcp.client.McpGatewayClient;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class AppointmentService {
  private static final TypeReference<Map<String, Object>> APPOINTMENT_RESPONSE = new TypeReference<>() {};

  private final McpGatewayClient mcpClient;

  public AppointmentService(McpGatewayClient mcpClient) {
    this.mcpClient = mcpClient;
  }

  public Map<String, Object> createHold(HoldRequest request, Authentication authentication) {
    return mcpClient.callAppointment(
        "create_appointment_hold",
        Map.of(
            "patientId", request.patientId().toString(),
            "clinician", request.clinician(),
            "specialty", request.specialty(),
            "startsAt", request.startsAt().toString()),
        authentication,
        APPOINTMENT_RESPONSE);
  }

  public Map<String, Object> confirmHold(UUID id, Authentication authentication) {
    return mcpClient.callAppointment(
        "confirm_appointment",
        Map.of("holdId", id.toString(), "confirmation", "CONFIRM"),
        authentication,
        APPOINTMENT_RESPONSE);
  }
}
