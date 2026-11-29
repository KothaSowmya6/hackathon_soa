# SwiftDispatch Logistics - Testing & Verification Guide

## 1. Automated Maven Build & Test Suites

Run from any microservice directory (or all 6):
```powershell
.\mvnw.cmd clean package
```

## 2. End-to-End Integration Flow (Direct REST via API Gateway `http://localhost:8080`)

1. **Check Eureka & Gateway Services:**
   `GET http://localhost:8080/system/services`
2. **Register / Login Customer:**
   `POST http://localhost:8080/auth/register` (role `CUSTOMER` or `DELIVERY_AGENT`; `ADMIN` self-registration returns `403`).
   `POST http://localhost:8080/auth/login` -> capture `token` and `id`.
3. **Create Shipment:**
   `POST http://localhost:8080/shipments` with `Authorization: Bearer <TOKEN>` -> returns `201 Created` with `trackingNumber` (`SD...`).
4. **Verify Auto-Initialized Tracking & History:**
   `GET http://localhost:8080/tracking/<TRACKING_NUMBER>` -> returns `BOOKED` snapshot and initial `history` entry.
5. **Verify Auto-Created In-App Notification:**
   `GET http://localhost:8080/notifications/customer/<CUSTOMER_ID>` with `Authorization: Bearer <TOKEN>` -> returns `SHIPMENT_CREATED` notification with `"isRead": false`.
6. **Mark Notification as Read:**
   `PUT http://localhost:8080/notifications/<NOTIF_ID>/read` -> returns `"isRead": true`.
7. **Delivery Agent GPS & Status Update:**
   Login as `agent@swiftdispatch.com`, then call `POST http://localhost:8080/tracking/<TRACKING_NUMBER>/location` -> updates `tracking_db`, syncs `shipment_db`, and creates `IN_TRANSIT` / `SHIPMENT_PICKED_UP` notification in `notification_db`.
8. **Role & Security Checks:**
   - No token on protected route -> `401 Unauthorized` JSON
   - Customer calling `GET /auth/users` or `GET /notifications` or another customer's `/shipments/customer/{otherId}` -> `403 Forbidden` JSON
   - Invalid tracking number -> `404 Not Found` JSON
   - External call to `/notifications/internal` via Gateway -> `403 Forbidden`
