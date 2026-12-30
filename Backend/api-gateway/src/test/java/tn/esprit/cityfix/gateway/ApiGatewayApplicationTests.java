package tn.esprit.cityfix.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

/**
 * Aucun service n'est enregistré (Eureka désactivé) : une requête autorisée finit dans le fallback 503.
 * Les tokens sont simulés (mockJwt), Keycloak n'a pas besoin de tourner.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "relay.registry-port=0", "relay.broker-port=0"})
@AutoConfigureWebTestClient
class ApiGatewayApplicationTests {

    @Autowired
    WebTestClient client;

    @Test
    void withoutTokenGives401() {
        client.get().uri("/api/reports/123").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void citizenCannotReachInterventions() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                .get().uri("/api/interventions/plan/1").exchange().expectStatus().isForbidden();
    }

    @Test
    void roleRuleAlsoAppliesToServiceNameRoute() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                .get().uri("/intervention-service/api/interventions/plan/1").exchange().expectStatus().isForbidden();
    }

    @Test
    void validTokenIsForwardedThenFallback503() {
        client.mutateWith(mockJwt().authorities(new SimpleGrantedAuthority("ROLE_CITIZEN")))
                .get().uri("/api/reports/123").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.title").isEqualTo("Service indisponible (fallback de la Gateway)");
    }

    @Test
    void docsAndHealthArePublic() {
        client.get().uri("/actuator/health").exchange().expectStatus().isOk();
        client.get().uri("/actuator/gateway/routes").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$[?(@.route_id=='report-service')]").exists();
    }

    @Test
    void keycloakRolesBecomeSpringRoles() {
        var jwt = org.springframework.security.oauth2.jwt.Jwt.withTokenValue("t").header("alg", "none")
                .claim("realm_access", java.util.Map.of("roles", java.util.List.of("ADMIN", "CITIZEN"))).build();
        var roles = SecurityConfig.realmRoles(jwt).stream().map(Object::toString).toList();
        org.assertj.core.api.Assertions.assertThat(roles).containsExactlyInAnyOrder("ROLE_ADMIN", "ROLE_CITIZEN");
    }
}
