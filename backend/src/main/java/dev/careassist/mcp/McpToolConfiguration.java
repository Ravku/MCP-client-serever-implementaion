package dev.careassist.mcp;

import dev.careassist.mcp.tools.AppointmentMcpTools;
import dev.careassist.mcp.tools.DocumentMcpTools;
import dev.careassist.mcp.tools.LabMcpTools;
import dev.careassist.mcp.tools.PatientMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpToolConfiguration {
  @Bean
  @ConditionalOnProperty(name = "careassist.role", havingValue = "patient")
  ToolCallbackProvider patientTools(PatientMcpTools tools) {
    return MethodToolCallbackProvider.builder().toolObjects(tools).build();
  }

  @Bean
  @ConditionalOnProperty(name = "careassist.role", havingValue = "lab")
  ToolCallbackProvider labTools(LabMcpTools tools) {
    return MethodToolCallbackProvider.builder().toolObjects(tools).build();
  }

  @Bean
  @ConditionalOnProperty(name = "careassist.role", havingValue = "appointment")
  ToolCallbackProvider appointmentTools(AppointmentMcpTools tools) {
    return MethodToolCallbackProvider.builder().toolObjects(tools).build();
  }

  @Bean
  @ConditionalOnProperty(name = "careassist.role", havingValue = "document")
  ToolCallbackProvider documentTools(DocumentMcpTools tools) {
    return MethodToolCallbackProvider.builder().toolObjects(tools).build();
  }
}
