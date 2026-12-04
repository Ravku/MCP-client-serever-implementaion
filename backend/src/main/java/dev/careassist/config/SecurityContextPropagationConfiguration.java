package dev.careassist.config;

import io.micrometer.context.ContextRegistry;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;

@Configuration
public class SecurityContextPropagationConfiguration {
  @PostConstruct
  void registerSecurityContextAccessor() {
    ContextRegistry.getInstance().registerThreadLocalAccessor(
        "spring-security",
        SecurityContextHolder::getContext,
        SecurityContextHolder::setContext,
        SecurityContextHolder::clearContext);
  }
}
