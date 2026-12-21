package com.awd.gateway;

import java.util.Map;
import java.util.Optional;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Un token Keycloak valide ne suffit pas : l'utilisateur doit aussi exister dans MS8
 * et son compte doit etre ACTIF.
 */
@Component
public class UtilisateurExisteFilter implements GlobalFilter, Ordered {

    private final WebClient ms8;

    public UtilisateurExisteFilter(@LoadBalanced WebClient.Builder builder) {
        this.ms8 = builder.baseUrl("http://ms8-utilisateurs").build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (path.equals("/api/utilisateurs/inscription") || !path.startsWith("/api/")) {
            return chain.filter(exchange);
        }
        return exchange.getPrincipal()
                .ofType(JwtAuthenticationToken.class)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(auth -> {
                    // Sans token (route publique) ou compte technique d'une application : rien a verifier
                    if (auth.isEmpty() || estCompteTechnique(auth.get().getToken())) {
                        return chain.filter(exchange);
                    }
                    return statutDansMs8(auth.get().getToken())
                            .flatMap(statut -> switch (statut) {
                                case "ACTIF" -> chain.filter(exchange);
                                case "INDISPONIBLE" -> refuser(exchange, HttpStatus.SERVICE_UNAVAILABLE);
                                default -> refuser(exchange, HttpStatus.FORBIDDEN);
                            });
                });
    }

    /** Renvoie le statut du compte, ABSENT s'il n'existe pas, INDISPONIBLE si MS8 ne repond pas. */
    private Mono<String> statutDansMs8(Jwt jwt) {
        return ms8.get()
                .uri("/api/utilisateurs/keycloak/{id}", jwt.getSubject())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getTokenValue())
                .retrieve()
                .bodyToMono(Map.class)
                .map(profil -> String.valueOf(profil.get("statut")))
                .onErrorResume(WebClientResponseException.NotFound.class, e -> Mono.just("ABSENT"))
                .onErrorResume(e -> Mono.just("INDISPONIBLE"));
    }

    private static boolean estCompteTechnique(Jwt jwt) {
        String nom = jwt.getClaimAsString("preferred_username");
        return jwt.hasClaim("client_id") && nom != null && nom.startsWith("service-account-");
    }

    private static Mono<Void> refuser(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
