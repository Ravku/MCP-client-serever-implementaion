package dev.careassist.mcp.tools;

import dev.careassist.mcp.security.McpAuthorization;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
@ConditionalOnProperty(name="careassist.role",havingValue="lab")
public class LabMcpTools {
  private final JdbcTemplate db;
  public LabMcpTools(JdbcTemplate db){this.db=db;}
  @Tool(name="list_lab_reports",description="List synthetic lab results for an authorized patient")
  public List<Map<String,Object>> reports(@ToolParam(description="Patient UUID") String patientId){
    UUID id=UUID.fromString(patientId); McpAuthorization.patient(db,id);
    db.update("insert into audit_events(actor,action,resource_type,resource_id,outcome) values(?,?,'patient',?,'ALLOW')",McpAuthorization.actor(),"LABS_READ",id.toString());
    return db.queryForList("select id,test_name,result_value,unit,reference_range,status,collected_at,source_label from lab_reports where patient_id=? order by collected_at desc",id);
  }
}
