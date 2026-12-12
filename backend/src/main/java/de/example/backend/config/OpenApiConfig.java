package de.example.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Lets the Swagger UI log in at Keycloak and send the access token with every request.
 */
@Configuration
public class OpenApiConfig {

    private static final String KEYCLOAK_SCHEME = "keycloak";

    @Bean
    OpenAPI openApi(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri) {
        OAuthFlow authorizationCodeFlow = new OAuthFlow()
                .authorizationUrl(issuerUri + "/protocol/openid-connect/auth")
                .tokenUrl(issuerUri + "/protocol/openid-connect/token");
        SecurityScheme keycloak = new SecurityScheme()
                .type(SecurityScheme.Type.OAUTH2)
                .flows(new OAuthFlows().authorizationCode(authorizationCodeFlow));
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(KEYCLOAK_SCHEME, keycloak))
                .addSecurityItem(new SecurityRequirement().addList(KEYCLOAK_SCHEME));
    }
}
