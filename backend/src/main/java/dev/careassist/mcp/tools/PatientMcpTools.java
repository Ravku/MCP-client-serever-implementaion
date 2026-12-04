package dev.careassist.mcp.tools;

import dev.careassist.mcp.security.McpAuthorization;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
@ConditionalOnProperty(name="careassist.role",havingValue="patient")
public class PatientMcpTools {
  private final JdbcTemplate db;
  public PatientMcpTools(JdbcTemplate db){this.db=db;}
  @Tool(name="get_patient_summary",description="Read a synthetic patient profile and medical history by patient UUID")
  public Map<String,Object> summary(@ToolParam(description="Patient UUID") String patientId){
    UUID id=UUID.fromString(patientId); McpAuthorization.patient(db,id);
    var rows=db.queryForList("select id,display_name,birth_date,blood_type,allergies,conditions,history from patients where id=?",id);
    db.update("insert into audit_events(actor,action,resource_type,resource_id,outcome) values(?,?,'patient',?,'ALLOW')",McpAuthorization.actor(),"PATIENT_READ",id.toString());
    return rows.isEmpty()?Map.of("error","not found"):McpAuthorization.jsonArrays(rows.get(0));
  }
}
