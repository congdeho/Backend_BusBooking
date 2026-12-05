# Admin implementation status

The admin roadmap is delivered incrementally under `/api/admin/v1` so existing customer APIs remain compatible.

## Local demo

When MySQL/Docker is unavailable, run `./mvnw spring-boot:run -Dspring-boot.run.profiles=demo` and start `admin-web` with `npm run dev`. The demo profile uses an isolated H2 database and seeds `admin@busbooking.local` / `admin123`; it does not alter the default MySQL profile.

## Implemented foundation

- Environment-only credentials and configurable CORS
- Flyway additive baseline and admin foundation migrations
- RFC 7807 validation/error responses with trace IDs
- Configurable roles, permissions, user-role assignments and depot scopes
- Immutable audit storage and read API
- Depot and parking-slot API with pagination, validation, optimistic locking and audit events
- Aggregate dashboard summary API
- React/TypeScript/Ant Design admin shell, session loading, permission-aware navigation, dashboard and depot management
- Fleet profiles, document-expiry alerts and maintenance work-order lifecycle
- Driver profiles, license-expiry alerts, conflict-safe shifts and leave requests
- Stops, versioned route definitions, ordered route stops and trip lifecycle
- Vehicle/driver conflict checks, operational document validation and crew assignment
- Per-trip seat inventory snapshots, pessimistic seat locking, expiring holds and legacy booking compatibility
- Counter booking with cash payment capture, booking history and soft cancellation that releases inventory
- Signed ticket QR, nonce rotation, idempotent check-in/boarding/use state machine and passenger manifest API
- Maven and frontend production builds

## Next delivery slices

1. Seat-layout templates, maintenance items/vendors and vehicle expenses
2. Driver documents, leave approval and trip crew assignment
3. Service-pattern preview/bulk generation and seat-layout templates
4. Customer CRM, support cases and notification delivery workflow
5. Refunds, cash sessions, reconciliation, fare rules, reports and support workflows

Every slice must include a Flyway migration, application ports, `/api/admin/v1` DTO contracts, permission checks, audit events, admin UI, and automated tests.
