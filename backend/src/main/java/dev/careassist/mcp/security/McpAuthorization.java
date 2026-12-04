package dev.careassist.mcp.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.util.UUID;
import java.util.*;
import java.sql.SQLException;

public final class McpAuthorization {
  private McpAuthorization() {}
  public static String actor(){return authenticatedCaller().getName();}
  private static JwtAuthenticationToken authenticatedCaller(){
    var auth=SecurityContextHolder.getContext().getAuthentication();
    if(!(auth instanceof JwtAuthenticationToken jwt))throw new AccessDeniedException("Authenticated MCP caller required");
    return jwt;
  }
  public static Map<String,Object> jsonArrays(Map<String,Object> row){
    var result=new LinkedHashMap<String,Object>(row);
    for(String key:List.of("allergies","conditions"))if(result.get(key) instanceof java.sql.Array a)try{result.put(key,Arrays.asList((Object[])a.getArray()));}catch(SQLException e){result.put(key,List.of());}
    return result;
  }
  public static void patient(JdbcTemplate db, UUID id){
    var auth=authenticatedCaller();
    String user=auth.getToken().getClaimAsString("preferred_username");
    Integer n=db.queryForObject("select count(*) from patients p where p.id=? and (p.external_subject=? or exists(select 1 from patient_access pa where pa.patient_id=p.id and pa.external_subject=?))",Integer.class,id,user==null?"":user,user==null?"":user);
    if(n==null||n!=1){db.update("insert into audit_events(actor,action,resource_type,resource_id,outcome) values(?,?,'patient',?,'DENY')",auth.getName(),"PATIENT_ACCESS_DENIED",id.toString());throw new AccessDeniedException("Patient access denied");}
  }
}
