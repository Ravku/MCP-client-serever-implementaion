package dev.careassist.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AuditService {
  private final JdbcTemplate db;

  public AuditService(JdbcTemplate db) {
    this.db = db;
  }

  public void record(Authentication authentication, String action, String resourceType, Object resourceId, String outcome) {
    db.update(
        "insert into audit_events(actor,action,resource_type,resource_id,outcome) values(?,?,?,?,?)",
        authentication.getName(),
        action,
        resourceType,
        resourceId == null ? null : resourceId.toString(),
        outcome);
  }

  public List<Map<String, Object>> getRecentEvents() {
    return db.queryForList(
        "select id,actor,action,resource_type,resource_id,outcome,occurred_at from audit_events order by occurred_at desc limit 100");
  }
}
