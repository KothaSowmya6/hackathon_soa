# SwiftDispatch Logistics - Complete API Documentation

All external client and frontend requests enter through the **API Gateway** (`http://localhost:8080`).
Internal service-to-service endpoints (`/*/internal/**`) are blocked at the API Gateway (`403 Forbidden`) and protected by `X-Internal-Secret`.

---

## Centralized Routing Table

| Route Pattern | Target Service | Port | Access Level |
| :--- | :--- | :--- | :--- |
| `/auth/**` | `AUTH-SERVICE` | `8081` | Public (`/register`, `/login`) / Authenticated (`/me`) / `ADMIN` (`/users`) |
| `/shipments/**` | `SHIPMENT-SERVICE` | `8082` | Public (`GET /shipments/tracking/**`) / Authenticated / `ADMIN` & `DELIVERY_AGENT` (`GET /shipments`, `PUT /{id}/status`) |
| `/tracking/**` | `TRACKING-SERVICE` | `8083` | Public lookup (`GET /tracking/**`, `POST /*/simulate`) / Customer-isolated when logged in as `CUSTOMER` / `ADMIN` & `DELIVERY_AGENT` (`POST /*/location`, `PUT /*/status`) |
| `/notifications/**` | `NOTIFICATION-SERVICE` | `8084` | Public (`GET /notifications/tracking/**`) / Authenticated owner (`/customer/**`, `/{id}/read`) / `ADMIN` (`GET /notifications`) / `ADMIN` & `DELIVERY_AGENT` (`POST /notifications`) |
| `/system/services` | `API-GATEWAY` | `8080` | Public live Eureka service status |

---

## 1. Auth Service (`/auth`)

- `POST /auth/register` — Public registration for `CUSTOMER` or `DELIVERY_AGENT` (`ADMIN` self-registration is rejected with `403`).
- `POST /auth/login` — Authenticates email/password via BCrypt and returns `{ token, type, id, name, email, role }`.
- `GET /auth/me` — Returns authenticated user profile (`401` if missing/invalid JWT).
- `GET /auth/users` — `ADMIN` only.

## 2. Shipment Service (`/shipments`)

- `POST /shipments` — Authenticated (`CUSTOMER` / `ADMIN`). Creates shipment (`BOOKED`), generates unique `SD...` tracking number, initializes tracking via `TRACKING-SERVICE`, and creates `SHIPMENT_CREATED` notification via `NOTIFICATION-SERVICE`.
- `GET /shipments` — `ADMIN` or `DELIVERY_AGENT`.
- `GET /shipments/{id}` — Owner `CUSTOMER`, `DELIVERY_AGENT`, or `ADMIN`.
- `GET /shipments/tracking/{trackingNumber}` — Public tracking lookup.
- `GET /shipments/customer/{customerId}` — Owner `CUSTOMER` or `ADMIN`/`DELIVERY_AGENT`.
- `PUT /shipments/{id}` — Update shipment details (owner `CUSTOMER` or `ADMIN`).
- `PUT /shipments/{id}/status` — `ADMIN` or `DELIVERY_AGENT`. Updates status, syncs tracking, and sends notification.
- `PUT /shipments/{id}/cancel` and `DELETE /shipments/{id}` — Safely cancels shipment (`CANCELLED`), syncs tracking, and sends `SHIPMENT_CANCELLED` notification (`CUSTOMER` can cancel own `BOOKED` shipments; `ADMIN` can cancel any non-delivered shipment).

## 3. Tracking Service (`/tracking`)

- `GET /tracking/{trackingNumber}` — Current snapshot + chronological `history`. Enforces ownership if authenticated as `CUSTOMER`.
- `GET /tracking/{trackingNumber}/latest` — Latest tracking event.
- `GET /tracking/{trackingNumber}/history` — Chronological tracking history list.
- `POST /tracking/{trackingNumber}/location` — `DELIVERY_AGENT` or `ADMIN`. Validates lat `[-90, 90]` & lon `[-180, 180]`, updates snapshot/history, syncs `SHIPMENT-SERVICE`, and creates notification in `NOTIFICATION-SERVICE`.
- `PUT /tracking/{trackingNumber}/status` — `DELIVERY_AGENT` or `ADMIN`. Updates status, syncs `SHIPMENT-SERVICE`, and creates notification.
- `POST /tracking/{trackingNumber}/simulate` — Runs asynchronous AP corridor simulation (`Vijayawada -> Guntur -> Ongole -> Markapur -> Customer Destination`).

## 4. Notification Service (`/notifications`)

Supported notification types: `SHIPMENT_CREATED`, `SHIPMENT_PICKED_UP`, `IN_TRANSIT`, `ARRIVED_AT_HUB`, `OUT_FOR_DELIVERY`, `DELIVERED`, `FAILED_DELIVERY`, `SHIPMENT_CANCELLED`.

- `GET /notifications` — `ADMIN` only. Returns all notifications ordered newest first.
- `GET /notifications/customer/{customerId}` — Owner `CUSTOMER`, `DELIVERY_AGENT`, or `ADMIN`.
- `GET /notifications/tracking/{trackingNumber}` — Notifications for a tracking number.
- `PUT /notifications/{id}/read` — Marks notification as read (`isRead: true`), verifying customer ownership.
- `PUT /notifications/customer/{customerId}/read-all` — Marks all customer notifications as read.
- `POST /notifications` — `ADMIN` or `DELIVERY_AGENT` manual alert dispatch.
- `POST /notifications/internal` — Internal Direct REST creation endpoint (requires `X-Internal-Secret`, blocked at API Gateway).

## 5. System Status (`/system/services`)

- `GET /system/services` — Returns live Eureka registration status (`UP` / `OFFLINE`), instance count, and ports for all 6 SwiftDispatch services.
