package dev.careassist.service;

import com.fasterxml.jackson.core.type.TypeReference;
import dev.careassist.mcp.client.McpGatewayClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientService {
  private static final TypeReference<Map<String, Object>> PATIENT_RESPONSE = new TypeReference<>() {};
  private static final TypeReference<List<Map<String, Object>>> LABS_RESPONSE = new TypeReference<>() {};

  private final McpGatewayClient mcpClient;

  public PatientService(McpGatewayClient mcpClient) {
    this.mcpClient = mcpClient;
  }

  public Map<String, Object> getPatient(UUID id, Authentication authentication) {
    Map<String, Object> patient = mcpClient.callPatient(
        "get_patient_summary",
        Map.of("patientId", id.toString()),
        authentication,
        PATIENT_RESPONSE);
    if (patient.containsKey("error")) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }
    return patient;
  }

  public List<Map<String, Object>> getLabs(UUID id, Authentication authentication) {
    return mcpClient.callLab(
        "list_lab_reports",
        Map.of("patientId", id.toString()),
        authentication,
        LABS_RESPONSE);
  }
}
