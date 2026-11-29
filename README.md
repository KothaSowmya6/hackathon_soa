# SwiftDispatch Logistics - Microservices Parcel Delivery & Tracking Platform

**SwiftDispatch Logistics** is an end-to-end parcel delivery, shipment booking, GPS tracking, and notification platform built on **Spring Boot 4.1.1**, **Spring Cloud 2025.1.3**, **PostgreSQL**, and **React 18 (Vite)**.

---

## 1. Architecture & Microservices

| Service | Service ID (Eureka) | Port | Database | Responsibilities |
| :--- | :--- | :--- | :--- | :--- |
| **Eureka Discovery Server** | `EUREKA-SERVER` | `8761` | — | Central service registry and heartbeat monitoring |
| **API Gateway** | `API-GATEWAY` | `8080` | — | Edge routing (`/auth/**`, `/shipments/**`, `/tracking/**`, `/notifications/**`, `/system/services`), CORS, JWT validation (`HS256`/`HS384`/`HS512`), `X-User-*` header enrichment, blocks external access to `/*/internal/**` |
| **Auth Service** | `AUTH-SERVICE` | `8081` | `auth_db` | User registration (`CUSTOMER`, `DELIVERY_AGENT`), BCrypt password hashing, JWT issuance, `/auth/me`, `/auth/users` |
| **Shipment Service** | `SHIPMENT-SERVICE` | `8082` | `shipment_db` | Shipment booking, `SD...` tracking ID generation, ownership isolation, status updates, safe cancellation, direct REST integration with Tracking & Notification services |
| **Tracking Service** | `TRACKING-SERVICE` | `8083` | `tracking_db` | Automatic tracking initialization, GPS coordinate validation, chronological tracking events, AP corridor simulation, direct REST notifications & status sync |
| **Notification Service** | `NOTIFICATION-SERVICE` | `8084` | `notification_db` | In-app notifications stored in PostgreSQL, deduplication, read/unread management, optional configurable SMTP email delivery |
| **React Frontend** | — | `5173` | — | Customer, Delivery Agent, Admin portals, Live GPS Map, Notifications Center, and Live Eureka Services dashboard |

### Direct REST Integration (No RabbitMQ / No Mandatory SMTP Required)
- When a shipment is created (`POST /shipments`), **Shipment Service** synchronously invokes **Tracking Service** (`POST /tracking/internal/init`) and **Notification Service** (`POST /notifications/internal`, type `SHIPMENT_CREATED`) via `@LoadBalanced WebClient` (Eureka discovery with `localhost` fallback and 3s timeouts).
- If Tracking or Notification services are temporarily offline, Shipment Service logs a warning and preserves the booking gracefully without failing the customer request.
- When a Delivery Agent or Admin updates GPS location or status (`POST /tracking/{trackingNumber}/location`, `PUT /tracking/{trackingNumber}/status`, `PUT /shipments/{id}/status`, `PUT /shipments/{id}/cancel`), status and notifications (`SHIPMENT_PICKED_UP`, `IN_TRANSIT`, `ARRIVED_AT_HUB`, `OUT_FOR_DELIVERY`, `DELIVERED`, `SHIPMENT_CANCELLED`) stay synchronized across PostgreSQL databases.

---

## 2. Database Design & Migrations

4 isolated PostgreSQL databases (`auth_db`, `shipment_db`, `tracking_db`, `notification_db`):
- `auth_db`: `users`, `roles`
- `shipment_db`: `shipments`
- `tracking_db`: `current_tracking`, `tracking_events`
- `notification_db`: `notifications` (`id`, `customer_id`, `tracking_number`, `message`, `notification_type`, `delivery_status`, `is_read`, `created_at`, `sent_at`)

Reversible SQL migration and rollback scripts are stored in `database/migrations/` (`01_notification_db_migrate.sql`, `02_shipment_db_migrate.sql`, etc.).

---

## 3. Configuration (`.env`)

Copy `.env.example` to `.env` at the project root before running:
- `DB_HOST`, `DB_PORT`, `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (minimum 64 chars)
- `INTERNAL_SERVICE_SECRET` (shared secret for Gateway -> Service and internal service-to-service calls)
- `EUREKA_SERVER_URL=http://localhost:8761/eureka/`
- `EMAIL_ENABLED=false` (in-app notifications work in PostgreSQL without SMTP)

Spring Boot loads `.env` automatically via `spring.config.import=optional:file:.env[.properties],optional:file:../.env[.properties]`.

---

## 4. Exact Startup Order

1. **Ensure PostgreSQL is running** on port `5432` with `auth_db`, `shipment_db`, `tracking_db`, `notification_db`.
2. **Start Eureka Server (`8761`)**: `cd eureka-server && .\mvnw.cmd spring-boot:run`
3. **Start Auth Service (`8081`)**: `cd auth-service && .\mvnw.cmd spring-boot:run`
4. **Start Notification Service (`8084`)**: `cd notification-service && .\mvnw.cmd spring-boot:run`
5. **Start Tracking Service (`8083`)**: `cd tracking-service && .\mvnw.cmd spring-boot:run`
6. **Start Shipment Service (`8082`)**: `cd shipment-service && .\mvnw.cmd spring-boot:run`
7. **Start API Gateway (`8080`)**: `cd api-gateway && .\mvnw.cmd spring-boot:run`
8. **Start Frontend (`5173`)**: `cd frontend && npm install && npm run dev`

Or run `start-all-services.bat` on Windows to launch all 6 backend services in order.

---

## 5. Build, Test & Troubleshooting

- **Build & test any service:** `cd <service-dir> && .\mvnw.cmd clean package`
- **API Reference:** See [API_DOCUMENTATION.md](API_DOCUMENTATION.md)
- **End-to-End Testing Guide:** See [TESTING.md](TESTING.md)
- **Troubleshooting:**
  - `401 Unauthorized`: Ensure `JWT_SECRET` matches across `.env` / services and sign in again if your token expired.
  - `503 Service Unavailable`: Wait 15–30 seconds for services to register with Eureka (`http://localhost:8761`), or inspect `/system/services` and `/services` in the frontend.
  - Notification email shows `SKIPPED`: Expected when `EMAIL_ENABLED=false`; in-app notifications are saved in `notification_db` and visible in `/notifications`.
