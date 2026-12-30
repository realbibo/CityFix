package tn.esprit.cityfix.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.stream.Collectors;

/**
 * Transmet l'identité vérifiée aux microservices :
 *  X-User-Id    = sub du token (identifiant Keycloak de l'utilisateur)
 *  X-User-Name  = preferred_username
 *  X-User-Roles = rôles du realm, séparés par des virgules (CITIZEN, AGENT, ADMIN)
 * Les en-têtes envoyés par le client sont d'abord supprimés : impossible de se faire passer pour un ADMIN
 * en ajoutant soi-même « X-User-Roles: ADMIN ».
 */
@Component
public class UserHeadersFilter implements GlobalFilter, Ordered {

    static final String USER_ID = "X-User-Id";
    static final String USER_NAME = "X-User-Name";
    static final String USER_ROLES = "X-User-Roles";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest cleaned = exchange.getRequest().mutate()
                .headers(h -> { h.remove(USER_ID); h.remove(USER_NAME); h.remove(USER_ROLES); })
                .build();
        ServerWebExchange base = exchange.mutate().request(cleaned).build();

        return ReactiveSecurityContextHolder.getContext()
                .map(SecurityContext::getAuthentication)
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(auth -> base.mutate().request(r -> r.headers(h -> {
                    h.set(USER_ID, auth.getToken().getSubject());
                    h.set(USER_NAME, auth.getName());
                    h.set(USER_ROLES, auth.getAuthorities().stream()
                            .map(GrantedAuthority::getAuthority)
                            .filter(a -> a.startsWith("ROLE_"))
                            .map(a -> a.substring("ROLE_".length()))
                            .collect(Collectors.joining(",")));
                })).build())
                .defaultIfEmpty(base)
                .flatMap(chain::filter);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
