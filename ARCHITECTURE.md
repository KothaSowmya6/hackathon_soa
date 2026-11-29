# SwiftDispatch Logistics - System Architecture

```mermaid
flowchart TD
    Client["React 18 Frontend (:5173)"] -->|Port 8080| GW["API Gateway (:8080)"]

    subgraph Service Discovery
        Eureka["Eureka Discovery Server (:8761)"]
    end

    GW <-->|Heartbeat & Routing Registry| Eureka

    subgraph Microservices Cluster
        Auth["Auth Service (:8081)"]
        Shipment["Shipment Service (:8082)"]
        Tracking["Tracking Service (:8083)"]
        Notification["Notification Service (:8084)"]
    end

    Auth <-->|Register & Discover| Eureka
    Shipment <-->|Register & Discover| Eureka
    Tracking <-->|Register & Discover| Eureka
    Notification <-->|Register & Discover| Eureka

    GW -->|lb://AUTH-SERVICE| Auth
    GW -->|lb://SHIPMENT-SERVICE| Shipment
    GW -->|lb://TRACKING-SERVICE| Tracking
    GW -->|lb://NOTIFICATION-SERVICE| Notification

    Shipment -->|Direct REST /tracking/internal/init| Tracking
    Shipment -->|Direct REST /notifications/internal| Notification
    Tracking -->|Direct REST /notifications/internal| Notification
    Tracking -->|Direct REST /shipments/internal/tracking/*/status| Shipment

    subgraph Data Tier - PostgreSQL
        DB1[("auth_db")]
        DB2[("shipment_db")]
        DB3[("tracking_db")]
        DB4[("notification_db")]
    end

    Auth --> DB1
    Shipment --> DB2
    Tracking --> DB3
    Notification --> DB4
```

---

## 1. Architectural Highlights

1. **Decoupled Database-Per-Service Pattern:**
   - `auth_db` (`users`, `roles`)
   - `shipment_db` (`shipments`)
   - `tracking_db` (`current_tracking`, `tracking_events`)
   - `notification_db` (`notifications`)
2. **Direct REST Choreography via Eureka & WebClient (No RabbitMQ Required):**
   - `ShipmentService` calls `TrackingService` (`/tracking/internal/init`) and `NotificationService` (`/notifications/internal`) directly using `@LoadBalanced WebClient` with `localhost` fallback and 3-second timeouts.
   - `TrackingService` calls `NotificationService` (`/notifications/internal`) and syncs status updates back to `ShipmentService` (`/shipments/internal/tracking/{trackingNumber}/status`).
   - All internal endpoints are blocked at the API Gateway (`/*/internal/**` -> `403`) and protected by `X-Internal-Secret`.
3. **Dual-Tier JWT Security:**
   - Edge validation in `api-gateway` supports `HS256`/`HS384`/`HS512`, strips spoofed headers, and injects `X-User-Id`, `X-User-Role`, `X-User-Email`, and `X-Internal-Secret`.
   - Downstream services enforce role-based access (`CUSTOMER`, `DELIVERY_AGENT`, `ADMIN`) and customer IDOR isolation.
