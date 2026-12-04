package dev.careassist.mcp.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.careassist.config.McpServerProperties;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientSseClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class McpGatewayClient {
  private static final Logger logger = LoggerFactory.getLogger(McpGatewayClient.class);
  private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(20);

  private final McpServerProperties servers;
  private final ObjectMapper objectMapper;

  public McpGatewayClient(McpServerProperties servers, ObjectMapper objectMapper) {
    this.servers = servers;
    this.objectMapper = objectMapper;
  }

  public <T> T callPatient(String tool, Map<String, Object> arguments, Authentication authentication, TypeReference<T> resultType) {
    return callTool(servers.patient(), tool, arguments, authentication, resultType);
  }

  public <T> T callLab(String tool, Map<String, Object> arguments, Authentication authentication, TypeReference<T> resultType) {
    return callTool(servers.lab(), tool, arguments, authentication, resultType);
  }

  public <T> T callAppointment(String tool, Map<String, Object> arguments, Authentication authentication, TypeReference<T> resultType) {
    return callTool(servers.appointment(), tool, arguments, authentication, resultType);
  }

  public <T> T callDocument(String tool, Map<String, Object> arguments, Authentication authentication, TypeReference<T> resultType) {
    return callTool(servers.document(), tool, arguments, authentication, resultType);
  }

  private <T> T callTool(
      String serverUrl,
      String tool,
      Map<String, Object> arguments,
      Authentication authentication,
      TypeReference<T> resultType) {
    if (serverUrl == null || serverUrl.isBlank()) {
      throw new McpGatewayException("MCP server URL is not configured");
    }

    if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A Keycloak bearer token is required");
    }

    var transport = HttpClientSseClientTransport.builder(serverUrl)
        .customizeRequest(request -> request.header(
            "Authorization",
            "Bearer " + jwtAuthentication.getToken().getTokenValue()))
        .objectMapper(objectMapper)
        .build();

    McpSyncClient client = McpClient.sync(transport)
        .clientInfo(new McpSchema.Implementation("careassist-gateway", "0.1.0"))
        .requestTimeout(REQUEST_TIMEOUT)
        .build();

    try (client) {
      client.initialize();
      List<String> availableTools = client.listTools().tools().stream()
          .map(McpSchema.Tool::name)
          .toList();
      if (!availableTools.contains(tool)) {
        logger.error("MCP server {} does not advertise requested tool {}; available tools: {}",
            serverUrl, tool, availableTools);
        throw new McpGatewayException(
            "MCP service does not advertise requested tool " + tool + "; advertised tools: " + availableTools);
      }
      McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(tool, arguments));
      if (Boolean.TRUE.equals(result.isError())) {
        throw toolError(tool, result.content());
      }
      return decodeResult(result.content(), resultType);
    } catch (ResponseStatusException exception) {
      throw exception;
    } catch (McpGatewayException exception) {
      throw exception;
    } catch (RuntimeException exception) {
      logger.warn("MCP tool {} failed with {}", tool, exception.getClass().getSimpleName());
      throw new McpGatewayException("MCP tool call failed: " + tool, exception);
    }
  }

  private <T> T decodeResult(List<McpSchema.Content> content, TypeReference<T> resultType) {
    String json = content.stream()
        .filter(McpSchema.TextContent.class::isInstance)
        .map(McpSchema.TextContent.class::cast)
        .map(McpSchema.TextContent::text)
        .filter(text -> !text.isBlank())
        .findFirst()
        .orElseThrow(() -> new McpGatewayException("MCP server returned an empty tool response"));
    try {
      return objectMapper.readValue(json, resultType);
    } catch (JsonProcessingException exception) {
      throw new McpGatewayException("MCP server returned an invalid tool response", exception);
    }
  }

  private ResponseStatusException toolError(String tool, List<McpSchema.Content> content) {
    String message = content.stream()
        .filter(McpSchema.TextContent.class::isInstance)
        .map(McpSchema.TextContent.class::cast)
        .map(McpSchema.TextContent::text)
        .filter(text -> !text.isBlank())
        .findFirst()
        .orElse("MCP tool returned an error");
    String normalized = message.toLowerCase(java.util.Locale.ROOT);
    logger.warn("MCP server returned an error result for tool {}", tool);
    if (normalized.contains("patient access denied")
        || normalized.contains("authenticated mcp caller required")) {
      return new ResponseStatusException(HttpStatus.FORBIDDEN, "MCP caller is not authorized");
    }
    if (normalized.contains("hold not found")) {
      return new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment hold not found");
    }
    if (normalized.contains("already confirmed")
        || normalized.contains("expired")
        || normalized.contains("slot is no longer available")) {
      return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
    if (normalized.contains("appointment time must be")) {
      return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "MCP tool request was rejected");
  }
}
