package com.swiftdispatch.gateway.exception;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GatewayGlobalErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayGlobalErrorHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        var response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus status = HttpStatus.SERVICE_UNAVAILABLE;
        String error = "Service Unavailable";
        String message = "Downstream microservice is currently unavailable. Please ensure the service is registered and running.";

        if (ex instanceof ResponseStatusException rse) {
            HttpStatusCode code = rse.getStatusCode();
            status = HttpStatus.resolve(code.value()) != null
                    ? HttpStatus.resolve(code.value())
                    : HttpStatus.INTERNAL_SERVER_ERROR;
            error = status.getReasonPhrase();
            if (status == HttpStatus.NOT_FOUND) {
                message = "Requested route or endpoint was not found.";
            } else if (status == HttpStatus.SERVICE_UNAVAILABLE) {
                message = "Target microservice is currently offline or not registered in Eureka.";
            } else if (status == HttpStatus.GATEWAY_TIMEOUT) {
                message = "Target microservice timed out while processing the request.";
            } else if (rse.getReason() != null) {
                message = rse.getReason();
            }
        }

        log.warn("Gateway error on {}: {} - {}", exchange.getRequest().getURI().getPath(), status.value(), ex.getMessage());

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String path = exchange.getRequest().getURI().getPath();
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                LocalDateTime.now(), status.value(), escape(error), escape(message), escape(path)
        );
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
