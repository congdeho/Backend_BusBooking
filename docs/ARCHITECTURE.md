# Backend BusBooking architecture

The backend follows a pragmatic Clean Architecture layout. Spring/JPA annotations still exist on the current domain model for compatibility; new business rules should move toward application ports and persistence adapters over time.

```text
presentation  ->  application  ->  domain
                     |
                     v
                infrastructure
```

## Package responsibilities

| Package | Responsibility | Allowed dependencies |
| --- | --- | --- |
| `presentation/rest` | HTTP controllers, status codes, request translation | application DTOs/services |
| `presentation/websocket` | STOMP endpoints and message translation | application services/DTOs |
| `application/dto` | Use-case input/output contracts | domain model where mapping requires it |
| `application/service` | Use cases, transactions, authorization decisions, orchestration | domain + infrastructure abstractions currently backed by Spring Data |
| `domain/model` | Booking, payment, seat, schedule and identity model | JPA annotations currently retained for schema compatibility |
| `infrastructure/persistence` | Spring Data repositories and database access | domain model |
| `infrastructure/security` | JWT parsing/filtering and Spring Security policy | application services, persistence |
| `infrastructure/config` | Spring, CORS, OpenAPI, WebSocket and HTTP client configuration | framework only |
| `infrastructure/integration` | VNPAY and QR integrations | framework/third-party libraries |

## Change guidelines

1. Start at the use case in `application/service`; keep controllers thin.
2. Keep external calls and framework configuration in `infrastructure`.
3. Do not expose JPA entities as a new HTTP contract; add DTO mapping instead.
4. Put booking/payment/seat state transitions inside a single application transaction and preserve callback idempotency.
5. When extracting a new outbound port, place the interface under `application/port/out` and implement it under `infrastructure`; migrate incrementally rather than mixing two patterns in one feature.

The current highest-risk flows are payment confirmation, seat locking/capacity updates, and in-memory WebSocket holds.

Some legacy CRUD endpoints still accept or return JPA entities directly to avoid changing their public JSON shape during this reorganization. New endpoints must use DTOs; those legacy endpoints should be migrated feature-by-feature with contract tests.

## DTO migration status

The following HTTP slices now use application request/response contracts:

- `User API`: `UserRequest` / `UserResponse`
- `Bus API`: `BusRequest` / `BusResponse`; driver relationships use `driverId`
- `Schedule API`: `ScheduleRequest` / `ScheduleResponse`; route and bus relationships use IDs
- `Booking API`: `BookingRequest` / `BookingResponse`; user, schedule and promotion relationships use IDs

Authentication profile internals and payment creation are the next candidates because they still reference domain entities at the presentation boundary.

For the migrated slices, outbound persistence contracts live under `application/port/out` (`UserStore`, `BusStore`, `DriverStore`, `RouteStore`, `ScheduleStore`). Their Spring Data implementations are under `infrastructure/persistence/adapter`; this is the reference pattern for the remaining services.
