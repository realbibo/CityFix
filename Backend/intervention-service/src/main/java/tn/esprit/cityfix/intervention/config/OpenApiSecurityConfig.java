package tn.esprit.cityfix.intervention.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Bouton « Authorize » de Swagger : connexion Keycloak (client cityfix-swagger).
 * Le token est vérifié par l'API Gateway, qui transmet ensuite X-User-Id / X-User-Roles à ce service.
 */
@Configuration
public class OpenApiSecurityConfig {

    @Bean
    OpenApiCustomizer keycloakAuthorizeButton(
            @Value("${KEYCLOAK_ISSUER:http://localhost:8180/realms/cityfix}") String issuer) {
        return api -> {
            if (api.getComponents() == null) {
                api.setComponents(new Components());
            }
            api.getComponents().addSecuritySchemes("keycloak", new SecurityScheme()
                    .type(SecurityScheme.Type.OAUTH2)
                    .description("Comptes de test : citizen / citizen123, agent / agent123, admin / admin123")
                    .flows(new OAuthFlows().password(new OAuthFlow()
                            .tokenUrl(issuer + "/protocol/openid-connect/token"))));
            api.addSecurityItem(new SecurityRequirement().addList("keycloak"));
        };
    }
}
