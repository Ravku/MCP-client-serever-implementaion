package dev.careassist.mcp.tools;

import dev.careassist.mcp.security.McpAuthorization;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import java.util.*;

@Component
@ConditionalOnProperty(name="careassist.role",havingValue="document")
public class DocumentMcpTools {
  private final JdbcTemplate db;
  public DocumentMcpTools(JdbcTemplate db){this.db=db;}
  @Tool(name="search_clinical_documents",description="Search synthetic clinical policies using PostgreSQL full text")
  public List<Map<String,Object>> search(@ToolParam(description="Search terms") String query){
    if(query==null||query.isBlank()||query.length()>300)throw new IllegalArgumentException("Search terms must be 1–300 characters");
    db.update("insert into audit_events(actor,action,resource_type,outcome) values(?,'DOCUMENT_SEARCH','clinical_document','ALLOW')",McpAuthorization.actor());
    return db.queryForList("select id,title,category,body,source_label from clinical_documents where to_tsvector('english',title||' '||body) @@ plainto_tsquery('english',?) order by title limit 8",query);
  }
}
