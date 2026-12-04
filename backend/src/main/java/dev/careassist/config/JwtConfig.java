package dev.careassist.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;

@Configuration
public class JwtConfig {
  @Bean JwtDecoder jwtDecoder(@Value("${OIDC_JWK_SET_URI:${OIDC_ISSUER:http://localhost:8081/realms/careassist}/protocol/openid-connect/certs}") String jwk,
                              @Value("${OIDC_ISSUER:http://localhost:8081/realms/careassist}") String issuer) {
    NimbusJwtDecoder decoder=NimbusJwtDecoder.withJwkSetUri(jwk).build();
    OAuth2TokenValidator<Jwt> validator=new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer));
    decoder.setJwtValidator(validator); return decoder;
  }
}
