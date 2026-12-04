package dev.careassist.controller;

import dev.careassist.mcp.client.McpGatewayException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class McpExceptionHandler {
  private static final Logger logger = LoggerFactory.getLogger(McpExceptionHandler.class);

  @ExceptionHandler(McpGatewayException.class)
  public ProblemDetail handleMcpFailure(McpGatewayException exception, HttpServletRequest request) {
    logger.warn("Downstream MCP request failed for {}", request.getRequestURI());
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.BAD_GATEWAY,
        "A downstream MCP service is unavailable");
  }
}
