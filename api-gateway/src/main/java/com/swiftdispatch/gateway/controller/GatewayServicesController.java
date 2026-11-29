package com.swiftdispatch.gateway.controller;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.ReactiveDiscoveryClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/system")
public class GatewayServicesController {

    private final ReactiveDiscoveryClient discoveryClient;
    private final WebClient webClient;

    @Value("${eureka.client.service-url.defaultZone:http://localhost:8761/eureka/}")
    private String eurekaUrl;

    private static final List<ServiceMeta> EXPECTED_SERVICES = List.of(
            new ServiceMeta("AUTH-SERVICE", "Auth Service", 8081, "/auth/**", "User registration, JWT login, profile & role management"),
            new ServiceMeta("SHIPMENT-SERVICE", "Shipment Service", 8082, "/shipments/**", "Shipment booking, tracking ID generation & customer order management"),
            new ServiceMeta("TRACKING-SERVICE", "Tracking Service", 8083, "/tracking/**", "GPS telemetry, checkpoint timeline & AP corridor route simulation"),
            new ServiceMeta("NOTIFICATION-SERVICE", "Notification Service", 8084, "/notifications/**", "Event-driven customer dispatch alerts, read tracking & email delivery"),
            new ServiceMeta("API-GATEWAY", "API Gateway", 8080, "/**", "Centralized edge routing, JWT validation & Eureka load balancing")
    );

    public GatewayServicesController(ReactiveDiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
        this.webClient = WebClient.create();
    }

    @GetMapping("/services")
    public Mono<Map<String, Object>> getServicesStatus() {
        Mono<Boolean> eurekaUpMono = checkEurekaHealth();

        Mono<List<Map<String, Object>>> servicesMono = Flux.fromIterable(EXPECTED_SERVICES)
                .flatMapSequential(meta -> discoveryClient.getInstances(meta.serviceId)
                        .collectList()
                        .map(instances -> toServiceStatus(meta, instances)))
                .collectList();

        return Mono.zip(eurekaUpMono, servicesMono)
                .map(tuple -> {
                    boolean eurekaUp = tuple.getT1();
                    List<Map<String, Object>> services = new java.util.ArrayList<>();

                    Map<String, Object> eurekaEntry = new LinkedHashMap<>();
                    eurekaEntry.put("serviceId", "EUREKA-SERVER");
                    eurekaEntry.put("displayName", "Eureka Discovery Server");
                    eurekaEntry.put("port", 8761);
                    eurekaEntry.put("route", "Registry (:8761)");
                    eurekaEntry.put("description", "Central service registry & health heartbeat hub");
                    eurekaEntry.put("status", eurekaUp ? "UP" : "OFFLINE");
                    eurekaEntry.put("instanceCount", eurekaUp ? 1 : 0);
                    eurekaEntry.put("instances", eurekaUp ? List.of("localhost:8761") : List.of());
                    services.add(eurekaEntry);
                    services.addAll(tuple.getT2());

                    long upCount = services.stream().filter(s -> "UP".equals(s.get("status"))).count();

                    Map<String, Object> response = new LinkedHashMap<>();
                    response.put("totalCount", services.size());
                    response.put("upCount", upCount);
                    response.put("services", services);
                    return response;
                });
    }

    private Mono<Boolean> checkEurekaHealth() {
        String baseUrl = eurekaUrl.replaceAll("/eureka/?$", "");
        return webClient.get()
                .uri(baseUrl + "/actuator/health")
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(2))
                .map(body -> body.contains("UP"))
                .onErrorReturn(false);
    }

    private Map<String, Object> toServiceStatus(ServiceMeta meta, List<ServiceInstance> instances) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("serviceId", meta.serviceId);
        map.put("displayName", meta.displayName);
        map.put("port", meta.defaultPort);
        map.put("route", meta.route);
        map.put("description", meta.description);
        map.put("status", instances.isEmpty() ? "OFFLINE" : "UP");
        map.put("instanceCount", instances.size());
        map.put("instances", instances.stream()
                .map(i -> i.getHost() + ":" + i.getPort())
                .toList());
        return map;
    }

    private record ServiceMeta(String serviceId, String displayName, int defaultPort, String route, String description) {
    }
}
