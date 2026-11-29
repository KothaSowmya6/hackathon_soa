package com.swiftdispatch.gateway.filter;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Component
public class JwtClaimsHeaderFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtClaimsHeaderFilter.class);

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${internal.service.secret:}")
    private String internalServiceSecret;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Strip client-supplied internal headers to prevent spoofing
        ServerHttpRequest.Builder sanitizedBuilder = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove("X-User-Email");
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Role");
                    headers.remove("X-Internal-Secret");
                });

        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = Jwts.parser()
                        .verifyWith(getSigningKey())
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                String email = claims.getSubject();
                Object userIdObj = claims.get("userId");
                Object roleObj = claims.get("role");

                String userId = userIdObj != null ? String.valueOf(userIdObj) : "";
                String role = roleObj != null ? String.valueOf(roleObj) : "";

                log.debug("Enriching gateway request: email={}, role={}, userId={}", email, role, userId);

                if (email != null) sanitizedBuilder.header("X-User-Email", email);
                if (!userId.isBlank()) sanitizedBuilder.header("X-User-Id", userId);
                if (!role.isBlank()) sanitizedBuilder.header("X-User-Role", role);
                if (internalServiceSecret != null && !internalServiceSecret.isBlank()) {
                    sanitizedBuilder.header("X-Internal-Secret", internalServiceSecret);
                }

                return chain.filter(exchange.mutate().request(sanitizedBuilder.build()).build());
            } catch (Exception e) {
                log.warn("Failed to parse claims in Gateway filter: {}", e.getMessage());
            }
        }

        return chain.filter(exchange.mutate().request(sanitizedBuilder.build()).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
