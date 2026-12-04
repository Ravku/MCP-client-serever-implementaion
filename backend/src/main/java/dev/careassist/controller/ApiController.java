package dev.careassist.controller;

import dev.careassist.dto.AskRequest;
import dev.careassist.dto.HoldRequest;
import dev.careassist.service.AppointmentService;
import dev.careassist.service.AssistantService;
import dev.careassist.service.AuditService;
import dev.careassist.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ApiController {
  private final PatientService patientService;
  private final AssistantService assistantService;
  private final AppointmentService appointmentService;
  private final AuditService auditService;

  public ApiController(
      PatientService patientService,
      AssistantService assistantService,
      AppointmentService appointmentService,
      AuditService auditService) {
    this.patientService = patientService;
    this.assistantService = assistantService;
    this.appointmentService = appointmentService;
    this.auditService = auditService;
  }

  @GetMapping("/patients/{id}")
  public Map<String, Object> patient(@PathVariable UUID id, Authentication auth) {
    return patientService.getPatient(id, auth);
  }

  @GetMapping("/patients/{id}/labs")
  public List<Map<String, Object>> labs(@PathVariable UUID id, Authentication auth) {
    return patientService.getLabs(id, auth);
  }

  @PostMapping("/assistant/ask")
  public Map<String, Object> ask(@Valid @RequestBody AskRequest request, Authentication auth) {
    return assistantService.ask(request, auth);
  }

  @PostMapping("/appointments/holds")
  public Map<String, Object> hold(@Valid @RequestBody HoldRequest request, Authentication auth) {
    return appointmentService.createHold(request, auth);
  }

  @PostMapping("/appointments/holds/{id}/confirm")
  public Map<String, Object> confirm(@PathVariable UUID id, Authentication auth) {
    return appointmentService.confirmHold(id, auth);
  }

  @GetMapping("/audit")
  @PreAuthorize("hasRole('clinician')")
  public List<Map<String, Object>> audit() {
    return auditService.getRecentEvents();
  }
}
