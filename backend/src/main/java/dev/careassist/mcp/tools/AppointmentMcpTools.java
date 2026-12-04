package dev.careassist.mcp.tools;

import dev.careassist.appointment.AppointmentPolicy;
import dev.careassist.mcp.security.McpAuthorization;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import java.util.*;

@Component
@ConditionalOnProperty(name="careassist.role",havingValue="appointment")
public class AppointmentMcpTools {
  private final JdbcTemplate db;
  public AppointmentMcpTools(JdbcTemplate db){this.db=db;}
  @Tool(name="create_appointment_hold",description="Create a 10-minute appointment preview; does not book until separately confirmed")
  @Transactional
  public Map<String,Object> hold(@ToolParam(description="Patient UUID") String patientId,@ToolParam(description="Clinician name") String clinician,@ToolParam(description="Specialty") String specialty,@ToolParam(description="ISO-8601 start time") String startsAt){
    UUID patient=UUID.fromString(patientId); McpAuthorization.patient(db,patient);
    if(clinician==null||clinician.isBlank()||clinician.length()>120||specialty==null||specialty.isBlank()||specialty.length()>80)throw new IllegalArgumentException("Clinician and specialty are required and must fit the allowed lengths");
    UUID id=UUID.randomUUID(); var instant=java.time.Instant.parse(startsAt); AppointmentPolicy.validateStart(instant,java.time.Instant.now());
    Integer booked=db.queryForObject("select count(*) from appointments where clinician=? and starts_at=? and status='BOOKED'",Integer.class,clinician,java.sql.Timestamp.from(instant));
    if(booked!=null&&booked>0)throw new IllegalStateException("That appointment slot is no longer available");
    java.time.Instant expiry=java.time.Instant.now().plus(java.time.Duration.ofMinutes(10));
    db.update("insert into booking_holds(id,patient_id,clinician,specialty,starts_at,created_by,expires_at) values(?,?,?,?,?,?,?)",id,patient,clinician,specialty,java.sql.Timestamp.from(instant),McpAuthorization.actor(),java.sql.Timestamp.from(expiry));
    db.update("insert into audit_events(actor,action,resource_type,resource_id,outcome) values(?,?,'appointment',?,'PENDING_CONFIRMATION')",McpAuthorization.actor(),"APPOINTMENT_HOLD",id.toString());
    return Map.of("holdId",id,"summary",specialty+" with "+clinician+" at "+instant,"expiresAt",expiry,"requiresConfirmation",true);
  }
  @Tool(name="confirm_appointment",description="Book a prior appointment hold only after the user explicitly says CONFIRM")
  @Transactional
  public Map<String,Object> confirm(@ToolParam(description="Appointment hold UUID") String holdId,@ToolParam(description="Must be exactly CONFIRM after user approval") String confirmation){
    AppointmentPolicy.requireConfirmation(confirmation);
    UUID id=UUID.fromString(holdId);

    var rows=db.queryForList("select patient_id,clinician,specialty,starts_at,confirmed_at,created_by,expires_at > now() as unexpired from booking_holds where id=? for update",id);
    if(rows.isEmpty())throw new IllegalArgumentException("Hold not found"); var h=rows.get(0);
    McpAuthorization.patient(db,(UUID)h.get("patient_id"));
    if(!McpAuthorization.actor().equals(h.get("created_by")))throw new AccessDeniedException("Only the hold creator can confirm");
    if(h.get("confirmed_at")!=null||!Boolean.TRUE.equals(h.get("unexpired")))throw new IllegalStateException("Hold is expired or already confirmed");
    Integer booked=db.queryForObject("select count(*) from appointments where clinician=? and starts_at=? and status='BOOKED'",Integer.class,h.get("clinician"),h.get("starts_at"));
    if(booked!=null&&booked>0)throw new IllegalStateException("That appointment slot is no longer available");
    UUID booking=UUID.randomUUID();
    try {
      db.update("insert into appointments(id,patient_id,clinician,specialty,starts_at,status,created_by) values(?,?,?,?,?,'BOOKED',?)",booking,h.get("patient_id"),h.get("clinician"),h.get("specialty"),h.get("starts_at"),McpAuthorization.actor());
    } catch(org.springframework.dao.DuplicateKeyException e) {
      throw new IllegalStateException("That appointment slot is no longer available");
    }
    db.update("update booking_holds set confirmed_at=now() where id=? and confirmed_at is null",id);
    db.update("insert into audit_events(actor,action,resource_type,resource_id,outcome) values(?,'APPOINTMENT_CONFIRMED','appointment',?,'BOOKED')",McpAuthorization.actor(),booking.toString());
    return Map.of("appointmentId",booking,"status","BOOKED","startsAt",h.get("starts_at"));
  }
}
