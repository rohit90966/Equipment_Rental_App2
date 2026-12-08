# Terra — Farmer Equipment Rental Platform (`equipmentRental`)

A full-stack **Agricultural Equipment Rental Marketplace** built with **Spring Boot 3.5.16 (Java 17)**, **PostgreSQL**, **Apache Kafka**, **Razorpay**, **Supabase Storage**, and **React 19 + Vite**.

It enables **Farmers (Renters)** to discover nearby agricultural machinery via GPS/Haversine distance, reserve equipment for specific date ranges, pay securely via Razorpay, and submit verified reviews; **Equipment Owners** to list machinery with up to 5 photos and GPS pickup coordinates and manage rental requests; and **Administrators** to oversee users, listings, bookings, operational event logs, and Kafka Dead Letter Topic (DLT) failures.

---

## Table of Contents

1. [Tech Stack](#1-tech-stack)
2. [High-Level Architecture](#2-high-level-architecture)
3. [Database Schema & Entities](#3-database-schema--entities)
4. [Authentication, JWT, Sessions & Cookies Strategy](#4-authentication-jwt-sessions--cookies-strategy)
5. [Backend Modules, Functions & Implemented Strategies](#5-backend-modules-functions--implemented-strategies)
6. [Complete REST API Reference](#6-complete-rest-api-reference)
7. [Frontend Architecture, Components & Utilities](#7-frontend-architecture-components--utilities)
8. [Database Seeding & Automated Tests](#8-database-seeding--automated-tests)
9. [Configuration & Environment Variables](#9-configuration--environment-variables)

---

## 1. Tech Stack

### Backend (`pom.xml`)
| Technology | Version / Artifact | Purpose |
|---|---|---|
| **Java & Spring Boot** | Java 17, `spring-boot-starter-parent` `3.5.16` | Core application runtime |
| **Spring Web & Validation** | `spring-boot-starter-web`, `spring-boot-starter-validation` | REST controllers & Jakarta Bean Validation |
| **Spring Data JPA / Hibernate** | `spring-boot-starter-data-jpa` | ORM, pessimistic locking, pagination, JPQL |
| **PostgreSQL** | `postgresql` runtime driver | Primary relational database (schema `app`) |
| **Spring Security + JJWT** | `spring-boot-starter-security`, `io.jsonwebtoken:jjwt-*` `0.12.6` | Stateless JWT auth, `HttpOnly` cookies, DB sessions, SPA CSRF |
| **Spring Kafka** | `spring-kafka` | Asynchronous email notifications with retry & DLT |
| **Spring Mail** | `spring-boot-starter-mail` | SMTP email delivery (Gmail TLS) |
| **Razorpay** | `RestClient` + `HmacSHA256` (plus `stripe-java` `34.0.0` in POM) | Order creation, HMAC-SHA256 signature verification, webhooks |
| **Supabase Storage** | `RestClient` HTTP integration | Object storage (`equipment-images` bucket) |
| **Lombok & Testing** | `lombok` `1.18.36`, `spring-boot-starter-test`, `spring-security-test` | Boilerplate reduction, JUnit 5, Mockito, MockMvc |

### Frontend (`frontend/package.json`)
| Technology | Version | Purpose |
|---|---|---|
| **React & React DOM** | `19.2.8` | Component UI |
| **Vite** | `8.3.0` | Dev server (`/api` & `/public` proxy to `localhost:8080`) & bundler |
| **React Router DOM** | `7.18.4` | Client-side routing & role-protected routes |
| **Axios** | `1.20.0` | HTTP client with `withCredentials`, XSRF, and 401 refresh retry |
| **Tailwind CSS** | `3.4.19` | Utility-first styling (`forest`, `lime-accent`, `ivory`, `sage`) |
| **Leaflet & React-Leaflet** | `1.9.4` / `5.0.0` | Interactive pickup maps & split-view marketplace map |
| **Framer Motion & Lucide React** | `14.1.0` / `1.55.0` | Animations and iconography |

---

## 2. High-Level Architecture

```mermaid
flowchart LR
    Browser["React 19 SPA (Vite :5173)"] -->|"Cookies (terra_access_token, terra_refresh_token, XSRF-TOKEN)"| Security["Spring Security Filter Chain (:8080)"]
    Security -->|"JwtAuthenticationFilter + CsrfCookieFilter"| Controllers["REST Controllers (/api/*)"]
    Controllers --> Services["Business Services"]
    Services -->|"JPA / Pessimistic Lock"| Postgres[("PostgreSQL (schema: app)")]
    Services -->|"Multipart Upload / Delete"| Supabase["Supabase Storage (equipment-images)"]
    Services -->|"Orders & HMAC Verification"| Razorpay["Razorpay REST API & Webhooks"]
    Services -->|"After-Commit Event"| Kafka["Kafka Topic: Email-Event"]
    Kafka -->|"4x Exponential Backoff"| Consumer["EmailConsumer -> SMTP"]
    Consumer -->|"Retries Exhausted"| DLT["Email-Event.DLT -> app.dlt_records"]
    Services -->|"@Async loggingExecutor"| OpEvents["OperationalEventService -> app.operational_events"]
```

---

## 3. Database Schema & Entities

All JPA entities map to the PostgreSQL `app` schema (`spring.jpa.properties.hibernate.default_schema=app`). Startup schema upgrades and constraints are applied idempotently by `DatabaseSchemaMigrationRunner`.

### Entities & Tables

1. **`User`** (`app.app_users`) — `entity/User.java`
   - **Columns**: `id` (PK), `fullName` (`100`), `email` (`150`, unique `uk_app_users_email`), `phone` (`20`, unique `uk_app_users_phone`), `passwordHash` (`255`), `role` (`UserRole`: `FARMER`, `EQUIPMENT_OWNER`, `ADMIN`), `address`, `village`, `district`, `state`, `postalCode`, `enabled` (`boolean`, default `true`), `createdAt`, `updatedAt`.
   - **Lifecycle**: `@PrePersist onCreate()`, `@PreUpdate onUpdate()`.

2. **`UserSession`** (`app.user_sessions`) — `entity/UserSession.java`
   - **Columns**: `id` (`VARCHAR(36)` UUID PK), `user_id` (FK → `app_users`, `ON DELETE CASCADE`), `refresh_token_hash` (`VARCHAR(128)` SHA-256 hex), `ip_address`, `user_agent` (`500`), `revoked` (`boolean`), `expires_at`, `created_at`, `last_accessed_at`.
   - **Indexes**: `idx_user_sessions_user_id`, `idx_user_sessions_refresh_hash`.
   - **Helper**: `isActiveAt(LocalDateTime now)` checks `!revoked && expiresAt != null && expiresAt.isAfter(now)`.

3. **`Equipment`** (`app.equipment`) — `entity/Equipment.java`
   - **Columns**: `id` (PK), `name` (`150`), `description` (`2000`), `category` (`EquipmentCategory`: `TRACTOR`, `HARVESTER`, `ROTAVATOR`, `CULTIVATOR`, `SEED_DRILL`, `SPRAYER`, `PLOUGH`, `THRESHER`, `IRRIGATION`, `OTHER`), `dailyRate` (`12,2`), `securityDeposit` (`12,2`), `available` (`boolean`), `status` (`EquipmentStatus`: `AVAILABLE`, `BOOKED`, `MAINTENANCE`, `INACTIVE`), `imageUrl` (`255`), `village`, `district`, `state`, `postalCode`, `latitude`, `longitude`, `pickupAddress` (`500`), `owner_id` (FK → `app_users`), `createdAt`, `updatedAt`.
   - **Indexes**: `idx_equipment_lat_lng` partial index where `latitude IS NOT NULL AND longitude IS NOT NULL`.

4. **`EquipmentImage`** (`app.equipment_images`) — `entity/EquipmentImage.java`
   - **Columns**: `id` (PK), `equipment_id` (FK → `equipment`, `ON DELETE CASCADE`), `storage_path` (`500`), `sort_order` (`int`), `uploaded_at`.
   - **Indexes**: `idx_equipment_images_equipment_id`, `idx_equipment_images_sort_order`.

5. **`Booking`** (`app.bookings`)
   - **Columns**: `id` (PK), `equipment_id` (FK), `renter_id` (FK), `startDate`, `endDate`, `dailyRate`, `totalDays`, `totalAmount`, `status` (`BookingStatus`: `PENDING_PAYMENT`, `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`, `ACTIVE`, `COMPLETED`), `notes`, `createdAt`, `updatedAt`.

6. **`Payment`** (`app.payments`)
   - **Columns**: `id` (PK), `booking_id` (FK), `amount`, `status` (`PaymentStatus`: `PENDING`, `PAID`, `SUCCESS`, `FAILED`, `REFUNDED`), `paymentProvider` (`"RAZORPAY"`), `razorpayOrderId`, `providerTransactionId` (Razorpay payment ID).

7. **`Review`** (`app.reviews`)
   - **Columns**: `id` (PK), `booking_id` (FK, unique 1 review per booking), `equipment_id` (FK), `reviewer_id` (FK), `rating` (`1..5`), `comment`, `createdAt`.

8. **`OperationalEvent`** (`app.operational_events`)
   - **Columns**: `id`, `timestamp`, `severity` (`INFO`, `WARN`, `ERROR`), `component`, `operation`, `message` (`2000`), `correlation_id`, `related_entity_id`, `exception_summary` (`500`).
   - **Indexes**: `idx_op_events_timestamp`, `idx_op_events_severity`.

9. **`DltRecord`** (`app.dlt_records`)
   - **Columns**: `id`, `topic`, `payload_summary` (`500` — sanitized, no PII body), `exception_summary` (`500`), `status` (`PENDING`, `REPLAYED`, `RESOLVED`), `replay_attempts`, `created_at`, `replayed_at`, `admin_note`.
   - **Indexes**: `idx_dlt_records_status`, `idx_dlt_records_created_at`.

### Startup Schema Migration (`DatabaseSchemaMigrationRunner`)
- Implements `ApplicationRunner.run(ApplicationArguments)` to apply PostgreSQL DDL that `hibernate.ddl-auto=update` cannot alter on existing tables:
  - Recreates `bookings_status_check` and `payments_status_check` constraints with all active enum values.
  - Adds `latitude`, `longitude`, `pickup_address` to `app.equipment` + partial spatial index `idx_equipment_lat_lng`.
  - Creates `app.equipment_images`, `app.operational_events`, `app.dlt_records`, and `app.user_sessions` tables and indexes if missing.
  - Adds `enabled` column to `app.app_users` if missing.

---

## 4. Authentication, JWT, Sessions & Cookies Strategy

The project uses **stateless JWT authentication** paired with **database-backed session tracking** and **`HttpOnly` cookies** (plus `Authorization: Bearer <token>` fallback for API clients).

### Token & Cookie Design
- **`terra_access_token` Cookie**: `HttpOnly`, `SameSite=Lax`, `Path=/`, `Max-Age=900s` (15 minutes). Contains signed HS256 JWT with claims:
  - `sub`: normalized user email
  - `jti`: unique token UUID
  - `userId`: database user ID
  - `role`: `UserRole` name
  - `sid`: `UserSession` UUID
  - `type`: `"access"`
- **`terra_refresh_token` Cookie**: `HttpOnly`, `SameSite=Lax`, `Path=/api/auth`, `Max-Age=7d`. Contains signed HS256 JWT with `type: "refresh"` and `sid`.
- **Refresh Token Rotation & Reuse Detection**: `UserSession` stores only the **SHA-256 hex hash** (`JwtService.hashToken`) of the active refresh token. On `/api/auth/refresh`, a new access + refresh token pair is issued, the hash is rotated, and the session expiry slides forward. If a previously rotated refresh token is replayed (hash mismatch), the entire `UserSession` is immediately revoked.
- **Throttled `lastAccessedAt` Updates**: `JwtAuthenticationFilter` updates `session.lastAccessedAt` only if older than 1 minute to avoid write amplification on every `GET` request.

### Security Components (`com.farm.equipmentRental.security` & `SecurityConfig`)
- **`JwtProperties`**: `@ConfigurationProperties(prefix = "app.jwt")` binding secret, expirations, cookie names, `cookieSecure`, `cookieSameSite`.
- **`JwtService`**:
  - `buildSigningKey(secret)`: Decodes Base64 secrets (`>= 32` bytes), or falls back to UTF-8 / SHA-256 key derivation.
  - `generateAccessToken(user, sessionId)` / `generateRefreshToken(user, sessionId)`
  - `parseClaims(token)`, `isValidAccessToken(token)`, `isValidRefreshToken(token)`
  - `extractEmail(claims)`, `extractSessionId(claims)`, `hashToken(token)`
- **`CookieService`**:
  - `addAuthCookies(response, accessToken, refreshToken)`
  - `clearAuthCookies(response)` (`Max-Age=0`)
  - `extractAccessTokenCookie(request)`, `extractRefreshTokenCookie(request)`, `extractCookieValue(request, name)`
- **`JwtAuthenticationFilter`** (`OncePerRequestFilter`):
  - `resolveAccessToken(request)`: Reads `terra_access_token` cookie first, then `Authorization: Bearer ...` header.
  - `authenticateToken(token, request)`: Validates signature/type/expiry, verifies `UserSession` is non-revoked and unexpired, loads `UserDetails` via `CustomUserDetailsService` and verifies `isEnabled()`, sets `SecurityContextHolder`, and attaches `CURRENT_SESSION_ID` request attribute. Invalid/expired tokens leave the context empty so public routes still succeed.
- **`RestAuthenticationEntryPoint` & `RestAccessDeniedHandler`**: Return structured JSON `ErrorResponse` (`401` without `WWW-Authenticate: Basic` browser popups; `403` on forbidden role/CSRF).
- **`SecurityConfig`**:
  - Configures CORS (`app.cors.allowed-origins`, `allowCredentials=true`).
  - Configures SPA CSRF using `CookieCsrfTokenRepository.withHttpOnlyFalse()`, `SpaCsrfTokenRequestHandler` (handles both XOR-encoded and plain `X-XSRF-TOKEN` headers), and `CsrfCookieFilter` (eagerly writes `XSRF-TOKEN` on `GET` requests).
  - Ignores CSRF on `/api/auth/login`, `/api/auth/register`, `/api/auth/refresh`, `/api/auth/logout`, `/api/users/register`, `/api/razorpay-webhook`, and any request carrying `Authorization: Bearer ...`.

---

## 5. Backend Modules, Functions & Implemented Strategies

### A. Authentication & User Management
- **`AuthService` & `AuthController`** (`/api/auth/*`):
  - `login(LoginRequest, HttpServletRequest, HttpServletResponse)`: Authenticates via `AuthenticationManager` (`DaoAuthenticationProvider` + `BCryptPasswordEncoder`), creates a `UserSession` capturing client IP (`X-Forwarded-For` fallback `remoteAddr`) and `User-Agent`, sets `HttpOnly` cookies, returns `AuthResponse`.
  - `register(UserRegistrationRequest, HttpServletRequest, HttpServletResponse)`: Delegates user creation to `AppUserService.registerUser`, then opens a `UserSession` and sets auth cookies.
  - `refresh(HttpServletRequest, HttpServletResponse)`: Validates `terra_refresh_token` cookie, enforces session active/enabled checks and reuse detection, rotates tokens & cookies.
  - `logout(HttpServletRequest, HttpServletResponse)`: Revokes the current `UserSession`, clears cookies and `SecurityContextHolder`.
  - `logoutAll(HttpServletResponse)`: Revokes all active sessions for the current user (`revokeAllActiveByUserId`) and clears cookies.
  - `getCurrentAuth(HttpServletRequest)`: Returns `AuthResponse` for the authenticated user (used by SPA on reload).
  - `getActiveSessions(HttpServletRequest)` & `revokeSession(sessionId, ...)`: Lists non-revoked sessions with `current` flag and allows revoking individual device sessions.
- **`AppUserService` & `AppUserController`** (`/api/users/*`):
  - `registerUser(UserRegistrationRequest)`: Normalizes email (`trim().toLowerCase()`), checks email/phone uniqueness (`409 Conflict`), blocks self-registration as `ADMIN` (`403 Forbidden`), hashes password with BCrypt.
  - `getUserById(id)`, `getAllUsers()`, `getUserByEmail(email)`: Enforces self-or-`ADMIN` access checks to prevent user enumeration.
- **`CurrentUserService`**:
  - `getCurrentUser()`: Extracts `Authentication` from `SecurityContextHolder`, rejects `null`, unauthenticated, or `AnonymousAuthenticationToken` (`AuthenticationCredentialsNotFoundException`), and loads the persisted `User` entity.
- **`CustomUserDetailsService`**:
  - `loadUserByUsername(email)`: Loads `User` and builds Spring Security `UserDetails` with `ROLE_<role>` and `.disabled(!user.isEnabled())`.

### B. Equipment & Geospatial Discovery (`EquipmentService` & `EquipmentController`)
- **CRUD & Ownership**:
  - `createEquipment(EquipmentCreateRequest, MultipartFile)`: Validates non-negative `dailyRate`/`securityDeposit` and paired `latitude`/`longitude` bounds (`[-90, 90]`, `[-180, 180]`), saves `Equipment`, and if an image is provided, uploads to Supabase Storage and records `EquipmentImage` (`sortOrder = 0`).
  - `getAllEquipment()`, `getAvailableEquipment()`, `getMyEquipment()`, `getEquipmentById(id)`, `getEquipmentByOwner(ownerId)`: Enriches each `EquipmentResponse` with ordered `imageUrls` via `enrichWithImages()`.
  - `updateEquipment(id, EquipmentUpdateRequest)`: Owner-or-Admin check, partial field updates.
  - `deleteEquipment(id)`: Owner-or-Admin check, blocks deletion if `PENDING`, `APPROVED`, or `ACTIVE` bookings exist (`409 Conflict`), removes objects from Supabase Storage, then deletes entity.
- **Geospatial Search Strategy (`findNearby`)**:
  - Validates coordinates and `radiusKm` (`1..200 km`).
  - Filters candidates with valid coordinates by `available`, `category`, and `maxPrice` (AND logic).
  - Computes great-circle distance using the **Haversine formula** (`EARTH_RADIUS_KM = 6371.0`), filters by `dist <= radiusKm`, rounds `distanceKm` to 1 decimal place, and sorts ascending by distance.
- **Multi-Image Strategy (`getImages`, `addImage`, `removeImage`)**:
  - Enforces configurable cap `app.equipment.max-images` (default `5`).
  - Uploads via `SupabaseStorageService.uploadImage` (`JPEG`, `PNG`, `WEBP`, max `10 MB`) with incremental `sortOrder`.
  - On `removeImage`, deletes DB row first, deletes object from Supabase Storage, and promotes the next image (`sortOrder` ascending) to `equipment.imageUrl`.

### C. Booking Workflow & Concurrency Control (`BookingService` & `BookingController`)
- **Concurrency & Double-Booking Prevention**:
  - `createBooking(BookingCreateRequest)` acquires a **pessimistic write lock** (`@Lock(LockModeType.PESSIMISTIC_WRITE)` via `EquipmentRepository.findByIdForUpdate`) on the `Equipment` row to serialize concurrent booking requests for the same machine.
  - Validates dates (`startDate >= today`, `endDate >= startDate`), prevents owners from booking their own equipment, checks `equipment.isAvailable() && status == AVAILABLE`, and checks `BookingRepository.findOverlappingBookings` against active statuses (`PENDING_PAYMENT`, `PENDING`, `APPROVED`, `ACTIVE`).
  - Calculates `totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1` and `totalAmount = dailyRate * totalDays`.
  - Saves booking in `PENDING_PAYMENT` and eagerly attempts `razorpayService.createOrderForBooking(savedBooking)` (falling back gracefully so `/api/create-order` can retry later).
- **State Machine (`validateStatusTransition`)**:
  - `PENDING_PAYMENT` → `CANCELLED` (or `PENDING` upon payment verification)
  - `PENDING` → `APPROVED`, `REJECTED`, `CANCELLED`
  - `APPROVED` → `ACTIVE`, `CANCELLED`
  - `ACTIVE` → `COMPLETED`
  - Terminal states (`REJECTED`, `CANCELLED`, `COMPLETED`) → no transitions allowed.
- **Authorization & Notifications**:
  - `updateBookingStatus(id, newStatus)` restricts `APPROVED`/`REJECTED`/`ACTIVE`/`COMPLETED` to owner/admin, re-checks date conflicts before `APPROVED`/`ACTIVE`, and sends `EmailEvent` on `APPROVED`/`REJECTED`.
  - `cancelBooking(id)` allows renter/owner/admin (blocking `CANCELLED`, `COMPLETED`, `ACTIVE`, `REJECTED`), and notifies the counterparty only if the booking was already past `PENDING_PAYMENT`.

### D. Payments & Webhook Reconciliation (`RazorpayService` & `RazorpayController`)
- **`createOrder(CreateOrderRequest)` / `createOrderForBooking(Booking)`**:
  - Verifies caller is the booking renter and status is `PENDING_PAYMENT`.
  - Converts `totalAmount` to paise (`movePointRight(2)`), validates minimum `100` paise.
  - **Order Reuse**: If a `PENDING` `Payment` with `razorpayOrderId` already exists, returns it instead of creating duplicate Razorpay orders.
  - Calls `POST https://api.razorpay.com/v1/orders` with Basic Auth (`keyId:keySecret`) and saves `Payment` (`PENDING`).
- **`verifyPayment(VerifyPaymentRequest)`**:
  - Computes `HMAC-SHA256(razorpayOrderId + "|" + razorpayPaymentId, keySecret)` and compares in **constant time** via `MessageDigest.isEqual(...)` to prevent timing attacks.
  - **Idempotency**: If already `PAID`/`SUCCESS` for the same `providerTransactionId`, returns success without duplicate emails or state mutations.
  - Transitions `Payment` → `PAID` and `Booking` → `PENDING` (awaiting owner approval), then dispatches confirmation `EmailEvent`s to both owner and renter.
- **`processWebhook(rawPayload, signature)`**:
  - Verifies `X-Razorpay-Signature` header using `webhookSecret` in constant time.
  - Handles `payment.captured` and `order.paid` events to asynchronously reconcile `PENDING_PAYMENT` bookings if client-side verification failed or timed out.
- **`getPaymentStatus(bookingId)`**: Returns payment & booking status for renter, owner, or admin.

### E. Reviews (`ReviewService` & `ReviewController`)
- `createReview(ReviewCreateRequest)`: Validates rating `1..5`, requires `BookingStatus.COMPLETED`, restricts to the booking's renter, and enforces one review per booking (`409 Conflict`).
- `getReviewsByEquipment(equipmentId)` & `getReviewById(id)`: Publicly readable review endpoints.

### F. Asynchronous Email & Dead Letter Handling (`kafka/`, `EmailService`)
- **`EmailProducer.sendMail(EmailEvent)`**:
  - Uses `TransactionSynchronizationManager` to defer `kafkaTemplate.send("Email-Event", emailEvent)` until **after the DB transaction commits** (`afterCommit()`), preventing phantom emails if a transaction rolls back.
- **`EmailConsumer`**:
  - `@KafkaListener(topics = "Email-Event")` with `@RetryableTopic(attempts = "4", backoff = @Backoff(delay = 1000, multiplier = 2.0), dltTopicSuffix = ".DLT")`.
  - Delegates SMTP sending to `EmailService.sendMail(to, body, subject)`.
  - **`@DltHandler handleDeadLetter(...)`**: When all 4 attempts fail, persists a `DltRecord` (`PENDING`) with a **sanitized summary** (`***@domain` + subject, omitting email body/PII) and records an `ERROR` `OperationalEvent`.

### G. Operational Event Logging (`OperationalEventService` & `AsyncConfig`)
- Dedicated bounded thread pool `loggingExecutor` (`core=2`, `max=4`, `queue=200`, discard policy on saturation) isolated from web request threads.
- `@Async("loggingExecutor")` with `@Transactional(propagation = Propagation.REQUIRES_NEW)` ensures logging commits independently and never rolls back business transactions, with SLF4J fallback on DB errors.

### H. Admin Oversight (`AdminService` & `AdminController`)
- Protected by `.requestMatchers("/api/admin/**").hasRole("ADMIN")`.
- `getDashboardStats()`: Aggregates user counts by role, equipment counts, booking counts by status, operational `ERROR`/`WARN` counts, and pending DLT count.
- `getUsers(...)`, `setUserEnabled(userId, enabled)` (prevents admin self-disable), `setUserRole(userId, newRole)` (blocks `ADMIN` promotion via API).
- `getEquipment(...)`, `getBookings(...)`, `getOperationalEvents(...)` (filtered by severity, component, date range, search).
- `getDltRecords(...)`, `replayDltRecord(dltId)` (idempotent replay tracking), `resolveDltRecord(dltId, note)`.

### I. Global Exception Handling (`GlobalExceptionHandler`)
- Centralizes REST error responses using `ErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`, `validationErrors`):
  - `ResourceNotFoundException` → `404`
  - `BadRequestException`, `MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException`, `IllegalArgumentException` → `400`
  - `ConflictException` → `409`
  - `ForbiddenOperationException`, `AccessDeniedException` → `403`
  - `AuthenticationException` → `401`
  - Fallback `Exception` → `500`

---

## 6. Complete REST API Reference

| Group | Method & Path | Access | Handler |
|---|---|---|---|
| **Health** | `GET /public/health` | Public | `PublicController.getHealth` |
| **Auth & Sessions** | `POST /api/auth/login` | Public | `AuthController.login` |
| | `POST /api/auth/register` | Public | `AuthController.register` |
| | `POST /api/auth/refresh` | Public (Refresh Cookie) | `AuthController.refresh` |
| | `POST /api/auth/logout` | Public | `AuthController.logout` |
| | `POST /api/auth/logout-all` | Authenticated | `AuthController.logoutAll` |
| | `GET /api/auth/me` | Authenticated | `AuthController.getCurrentUser` |
| | `GET /api/auth/sessions` | Authenticated | `AuthController.getActiveSessions` |
| | `DELETE /api/auth/sessions/{sessionId}` | Authenticated | `AuthController.revokeSession` |
| **Users** | `POST /api/users/register` | Public | `AppUserController.registerUser` |
| | `GET /api/users/{id}` | Self or `ADMIN` | `AppUserController.getUserById` |
| | `GET /api/users` | `ADMIN` | `AppUserController.getAllUsers` |
| | `GET /api/users/email/{email}` | Self or `ADMIN` | `AppUserController.getUserByEmail` |
| **Equipment** | `GET /api/equipment` | Public | `EquipmentController.getAllEquipment` |
| | `GET /api/equipment/available` | Public | `EquipmentController.getAvailableEquipment` |
| | `GET /api/equipment/{id}` | Public | `EquipmentController.getEquipmentById` |
| | `GET /api/equipment/nearby` | Authenticated | `EquipmentController.findNearby` |
| | `GET /api/equipment/my-equipment` | Authenticated | `EquipmentController.getMyEquipment` |
| | `GET /api/equipment/owner/{ownerId}` | Authenticated | `EquipmentController.getEquipmentByOwner` |
| | `POST /api/equipment` | Authenticated (Multipart) | `EquipmentController.createEquipment` |
| | `PUT /api/equipment/{id}` | Owner or `ADMIN` | `EquipmentController.updateEquipment` |
| | `DELETE /api/equipment/{id}` | Owner or `ADMIN` | `EquipmentController.deleteEquipment` |
| | `GET /api/equipment/{id}/images` | Authenticated | `EquipmentController.getImages` |
| | `POST /api/equipment/{id}/images` | Owner or `ADMIN` | `EquipmentController.addImage` |
| | `DELETE /api/equipment/{equipmentId}/images/{imageId}` | Owner or `ADMIN` | `EquipmentController.removeImage` |
| **Bookings** | `POST /api/bookings` | Authenticated | `BookingController.createBooking` |
| | `GET /api/bookings/my-bookings` | Authenticated | `BookingController.getMyBookings` |
| | `GET /api/bookings/{id}` | Renter / Owner / `ADMIN` | `BookingController.getBookingById` |
| | `GET /api/bookings` | Authenticated (scoped) | `BookingController.getAllBookings` |
| | `GET /api/bookings/renter/{renterId}` | Self or `ADMIN` | `BookingController.getBookingsByRenter` |
| | `GET /api/bookings/equipment/{equipmentId}` | Owner or `ADMIN` | `BookingController.getBookingsByEquipment` |
| | `PUT /api/bookings/{id}/cancel` | Renter / Owner / `ADMIN` | `BookingController.cancelBooking` |
| **Payments** | `POST /api/create-order` | Authenticated (Renter) | `RazorpayController.createOrder` |
| | `POST /api/verify-payment` | Authenticated (Renter) | `RazorpayController.verifyPayment` |
| | `GET /api/bookings/{bookingId}/payment-status` | Renter / Owner / `ADMIN` | `RazorpayController.getPaymentStatus` |
| | `POST /api/razorpay-webhook` | Public (HMAC Signed) | `RazorpayController.handleWebhook` |
| **Reviews** | `POST /api/reviews` | Authenticated (Renter) | `ReviewController.createReview` |
| | `GET /api/reviews/equipment/{equipmentId}` | Public | `ReviewController.getReviewsByEquipment` |
| | `GET /api/reviews/{id}` | Authenticated | `ReviewController.getReviewById` |
| **Admin** | `GET /api/admin/stats` | `ADMIN` | `AdminController.getStats` |
| | `GET /api/admin/users` | `ADMIN` | `AdminController.getUsers` |
| | `PUT /api/admin/users/{id}/enable` | `ADMIN` | `AdminController.enableUser` |
| | `PUT /api/admin/users/{id}/disable` | `ADMIN` | `AdminController.disableUser` |
| | `PUT /api/admin/users/{id}/role` | `ADMIN` | `AdminController.setUserRole` |
| | `GET /api/admin/equipment` | `ADMIN` | `AdminController.getEquipment` |
| | `GET /api/admin/bookings` | `ADMIN` | `AdminController.getBookings` |
| | `GET /api/admin/events` | `ADMIN` | `AdminController.getOperationalEvents` |
| | `GET /api/admin/kafka/dlt` | `ADMIN` | `AdminController.getDltRecords` |
| | `POST /api/admin/kafka/dlt/{id}/replay` | `ADMIN` | `AdminController.replayDltRecord` |
| | `POST /api/admin/kafka/dlt/{id}/resolve` | `ADMIN` | `AdminController.resolveDltRecord` |

---

## 7. Frontend Architecture, Components & Utilities

### API Client, Contexts & Utilities
- **`frontend/src/api/axios.js`**:
  - Configures Axios with `baseURL: VITE_API_BASE_URL || '/api'`, `withCredentials: true`, `withXSRFToken: true`, `xsrfCookieName: 'XSRF-TOKEN'`, `xsrfHeaderName: 'X-XSRF-TOKEN'`.
  - Implements a deduplicated `401` response interceptor (`refreshPromise`) that automatically calls `POST /auth/refresh` and retries the failed request, invoking `unauthorizedHandler` on refresh failure.
- **`frontend/src/context/AuthContext.jsx`**:
  - `AuthProvider` & `useAuth()`: Hydrates session on mount via `GET /auth/me` (`initializing` state), provides `login`, `register`, `logout`, `logoutAll`, `user`, `sessionId`, `isAuthenticated`, `isFarmer`, `isOwner`, `isAdmin`.
- **`frontend/src/context/ThemeCookieContext.jsx`** & **`frontend/src/utils/cookie.js`**:
  - Manages `light`/`dark` theme persisted in browser cookie `terra_theme` via `getCookie`, `setCookie`, `eraseCookie`.
- **`frontend/src/utils/equipmentImages.js`**:
  - `CATEGORY_METADATA` (labels, fallback imagery, descriptions, power/rate ranges) & `getEquipmentImageUrl(imageUrl, category)` resolving `/images/...`, `http(s)://...`, or Supabase Storage bucket paths.
- **`frontend/src/services/razorpayService.js`**:
  - `loadRazorpayScript()`: Dynamically loads `https://checkout.razorpay.com/v1/checkout.js`.
  - `initiateRazorpayCheckout(...)`: Creates/reuses order via `POST /create-order`, opens Razorpay Checkout modal, and verifies signature via `POST /verify-payment` with duplicate-launch guard (`isCheckoutActive`).

### Components & Pages (`frontend/src/App.jsx`)
- **`Navbar.jsx`**: Sticky navigation, theme cookie switcher, role-aware dashboard link, profile dropdown with **Sign Out** and **Sign Out All Devices**, responsive mobile drawer.
- **`ProtectedRoute.jsx`**: Waits for `initializing` session check before redirecting unauthenticated or unauthorized users.
- **`LocationPicker.jsx`**: Interactive Leaflet map with browser geolocation (`navigator.geolocation`), draggable marker, click-to-place, and OpenStreetMap Nominatim reverse geocoding.
- **`LandingPage.jsx`**: Hero, category showcase, available machinery preview, and owner onboarding CTAs.
- **`MarketplacePage.jsx`**: Category/keyword/price filters, automatic browser geolocation + client-side `haversineKm` distance sorting, and Grid / Split-Map view (`react-leaflet`).
- **`EquipmentDetailPage.jsx`**: Multi-image gallery, pickup map, date-range cost calculator, booking creation, Razorpay checkout flow, and completed-booking review submission.
- **`FarmerDashboard.jsx`**: Renter's reservations overview, Razorpay payment trigger for `PENDING_PAYMENT` bookings, and cancellation actions.
- **`OwnerDashboard.jsx`**: Fleet management, multi-image equipment creation modal with `LocationPicker`, and booking management.
- **`AdminDashboard.jsx`**: Tabbed oversight console (`overview`, `users`, `equipment`, `bookings`, `events`, `dlt`) with search, pagination, user enable/disable, role assignment, and DLT replay/resolve modals.
- **`LoginPage.jsx`** & **`RegisterPage.jsx`**: JWT cookie sign-in and role-selectable (`FARMER` / `EQUIPMENT_OWNER`) registration.

---

## 8. Database Seeding & Automated Tests

### Database Seeder (`DatabaseSeederTest.java`)
- Purges all tables in foreign-key-safe order (`reviews`, `payments`, `bookings`, `equipment_images`, `equipment`, `dlt_records`, `operational_events`, `user_sessions`, `app_users`).
- Seeds **1 Admin** (`admin@terra.com` / `Admin@123`), **5 Equipment Owners** (`Owner@123`), **4 Farmers** (`Farmer@123`), and **19 Equipment Listings** across all 9 categories with **50 verified equipment image URLs**.

### Test Suite (`src/test/java/com/farm/equipmentRental/`)
- `JwtServiceTest`: Access/refresh JWT generation, claim extraction, type isolation, expiration, tampering rejection, SHA-256 hashing.
- `AuthSecurityIntegrationTest`: `@WebMvcTest` with `SecurityConfig` testing login `HttpOnly` cookies, `UserSession` creation, `401`/`403` JSON handlers, cookie & Bearer auth, revoked-session rejection, refresh token rotation, logout cookie clearing, and SPA CSRF enforcement.
- `ControllerMappingTest`: `@WebMvcTest` controller endpoint mapping & validation tests (security filters excluded).
- `CurrentUserServiceTest`: SecurityContext principal resolution & error handling.
- `AppUserServiceTest`, `BookingServiceTest`, `RazorpayServiceTest`, `ReviewServiceTest`: Service-layer unit tests with Mockito.
- `EquipmentRentalApplicationTests`: Full `@SpringBootTest` context load check.

---

## 9. Configuration & Environment Variables

Configured in `src/main/resources/application.properties` (with environment variable overrides):

| Property | Env Var / Default | Purpose |
|---|---|---|
| `spring.datasource.*` | `jdbc:postgresql://localhost:5432/Terra` | PostgreSQL connection (`schema=app`) |
| `app.jwt.secret` | `JWT_SECRET` (dev base64 default) | HMAC-SHA256 JWT signing key |
| `app.jwt.access-expiration-ms` | `JWT_ACCESS_EXPIRATION_MS` (`900000`) | Access token TTL (15 min) |
| `app.jwt.refresh-expiration-ms` | `JWT_REFRESH_EXPIRATION_MS` (`604800000`) | Refresh/session TTL (7 days) |
| `app.jwt.cookie-secure` | `JWT_COOKIE_SECURE` (`false`) | `Secure` cookie flag (set `true` on HTTPS) |
| `app.jwt.cookie-same-site` | `JWT_COOKIE_SAME_SITE` (`Lax`) | `SameSite` cookie attribute |
| `app.cors.allowed-origins` | `CORS_ALLOWED_ORIGINS` (`http://localhost:5173,...`) | Allowed CORS origins |
| `supabase.url` / `supabase.secret-key` | `SUPABASE_URL`, `SUPABASE_SECRET_KEY` | Supabase Storage credentials |
| `razorpay.key-id` / `key-secret` / `webhook-secret` | `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` | Razorpay API & webhook HMAC |
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker address |
| `spring.mail.*` | `MAIL_USERNAME`, `MAIL_APP_PASSWORD` | Gmail SMTP TLS credentials |
| `app.equipment.max-images` | `5` | Max images per equipment listing |
| `app.logging.retention-days` | `30` | Operational event retention |
