package com.swiftdispatch.tracking.config;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class InstanceIdentityFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(InstanceIdentityFilter.class);

    @Value("${server.port:8083}")
    private String serverPort;

    @Value("${eureka.instance.instance-id:TRACKING-SERVICE}")
    private String instanceId;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        response.setHeader("X-Instance-Port", serverPort);
        response.setHeader("X-Instance-Id", instanceId);
        log.info("[INSTANCE:{}] {} {}", serverPort, request.getMethod(), request.getRequestURI());
        filterChain.doFilter(request, response);
    }
}
