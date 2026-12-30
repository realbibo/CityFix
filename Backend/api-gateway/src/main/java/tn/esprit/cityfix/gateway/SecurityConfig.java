package tn.esprit.cityfix.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Sécurité centralisée : la Gateway vérifie le JWT Keycloak une seule fois pour tous les services.
 * Sans token → 401. Token valide mais mauvais rôle → 403.
 * Chaque règle existe sous deux formes : /api/... (route métier) et /{service}/api/... (route par nom de service,
 * utilisée par Swagger) ; sinon on pourrait contourner une règle en passant par l'autre URL.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)   // API sans session ni cookie : le JWT suffit
                .cors(cors -> { })                            // utilise spring.cloud.gateway.globalcors
                .authorizeExchange(auth -> auth
                        // Public : pré-vol CORS, santé, documentation, fallback, endpoints hello
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/actuator/**", "/fallback",
                                "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**",
                                "/*/api-docs", "/*/v3/api-docs", "/*/v3/api-docs/**", "/*/openapi.json",
                                "/*/api/v1/hello", "/api/ai/health").permitAll()

                        // Interventions : agents de terrain et administrateurs
                        .pathMatchers(both("/api/interventions/**")).hasAnyRole("AGENT", "ADMIN")
                        // Départements et agents : lecture pour tous les connectés, modification ADMIN
                        .pathMatchers(HttpMethod.GET, both("/api/departments/**", "/api/agents/**")).authenticated()
                        .pathMatchers(both("/api/departments/**", "/api/agents/**")).hasRole("ADMIN")
                        // SLA : tableau de bord agents / admin
                        .pathMatchers(both("/api/sla/**")).hasAnyRole("AGENT", "ADMIN")
                        // IA : file de revue manuelle réservée aux ADMIN
                        .pathMatchers(both("/api/ai/review-queue/**")).hasRole("ADMIN")

                        // Tout le reste de l'API : il suffit d'être connecté (CITIZEN, AGENT ou ADMIN)
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakRoles())))
                .build();
    }

    /** "/api/sla/**" → { "/api/sla/**", "/*-service/api/sla/**" } */
    private static String[] both(String... paths) {
        return java.util.Arrays.stream(paths)
                .flatMap(p -> java.util.stream.Stream.of(p, "/*-service" + p))
                .toArray(String[]::new);
    }

    /** Keycloak met les rôles du realm dans le claim realm_access.roles ; Spring attend des autorités ROLE_xxx. */
    static Converter<Jwt, Mono<AbstractAuthenticationToken>> keycloakRoles() {
        return jwt -> Mono.just(new JwtAuthenticationToken(jwt, realmRoles(jwt), jwt.getClaimAsString("preferred_username")));
    }

    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .map(Object::toString)
                .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
                .toList();
    }
}
