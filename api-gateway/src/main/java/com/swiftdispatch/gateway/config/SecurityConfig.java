package com.swiftdispatch.gateway.config;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import reactor.core.publisher.Mono;

@Configuration
public class SecurityConfig {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
        return token -> Mono.fromCallable(() -> {
            try {
                Jws<Claims> jws = Jwts.parser()
                        .verifyWith(key)
                        .build()
                        .parseSignedClaims(token);

                Claims payload = jws.getPayload();
                Map<String, Object> headers = new LinkedHashMap<>(jws.getHeader());
                if (headers.isEmpty()) {
                    headers.put("alg", "HS256");
                }
                Map<String, Object> claims = new LinkedHashMap<>(payload);
                if (claims.isEmpty()) {
                    claims.put("sub", "");
                }

                Instant issuedAt = payload.getIssuedAt() != null ? payload.getIssuedAt().toInstant() : Instant.now();
                Instant expiresAt = payload.getExpiration() != null ? payload.getExpiration().toInstant() : null;

                return new Jwt(token, issuedAt, expiresAt, headers, claims);
            } catch (Exception ex) {
                throw new BadJwtException("Invalid or expired JWT token", ex);
            }
        });
    }

    @Bean
    public ServerAuthenticationEntryPoint serverAuthenticationEntryPoint() {
        return (exchange, ex) -> writeReactiveError(exchange, HttpStatus.UNAUTHORIZED,
                "Unauthorized", "Authentication required or JWT token is invalid/expired.");
    }

    @Bean
    public ServerAccessDeniedHandler serverAccessDeniedHandler() {
        return (exchange, ex) -> writeReactiveError(exchange, HttpStatus.FORBIDDEN,
                "Forbidden", "Access denied. You do not have permission for this resource.");
    }

    private Mono<Void> writeReactiveError(ServerWebExchange exchange,
                                          HttpStatus status, String error, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String path = exchange.getRequest().getURI().getPath();
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                LocalDateTime.now(), status.value(), error, message, path == null ? "" : path.replace("\"", "\\\"")
        );
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(serverAuthenticationEntryPoint())
                        .accessDeniedHandler(serverAccessDeniedHandler())
                )
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/*/internal/**").denyAll()
                        .pathMatchers(HttpMethod.POST, "/auth/register", "/auth/login").permitAll()
                        .pathMatchers(HttpMethod.GET, "/tracking/**").permitAll()
                        .pathMatchers(HttpMethod.POST, "/tracking/*/simulate").permitAll()
                        .pathMatchers(HttpMethod.GET, "/shipments/tracking/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/notifications/tracking/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/system/services").permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        .pathMatchers("/error").permitAll()
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(serverAuthenticationEntryPoint())
                        .jwt(jwt -> {})
                )
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(Arrays.asList("Authorization", "Content-Type", "X-Requested-With", "Accept", "X-User-Id", "X-User-Role", "X-User-Email"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
