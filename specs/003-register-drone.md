# Spec: 003 — Register a Drone

## Story

As a fleet administrator, I want to register a new drone with a name and maximum cargo capacity,
so that it becomes available as a target for order creation without being seeded directly through
the repository.

## Baseline

Specs 001 and 002 are implemented and merged. The repository now contains:

- `Drone` (`id`, `name`, `maxCapacityKg`) — no `@Table` override, so it maps to table `drone`.
  `maxCapacityKg` is `BigDecimal(precision = 10, scale = 3)`.
- `DroneRepository`, a bare `JpaRepository<Drone, Long>` with no derived query methods.
- `POST /api/orders` and `GET /api/drones/{droneId}/orders` — the only two endpoints. No
  drone-provisioning endpoint exists; both prior specs explicitly called this out of scope.
  Drones are currently created only via `droneRepository.save(...)` in test fixtures, plus a
  `data.sql` seed (added outside the spec process, for manual/dev testing) that inserts one drone
  at startup.
- `ErrorCode` has two values: `ORDER_EXCEEDS_DRONE_CAPACITY`, `DRONE_NOT_FOUND`.
- `GlobalExceptionHandler` maps `DroneNotFoundException` → 404 and
  `OrderExceedsDroneCapacityException` → 422. No validation-error mapping exists yet, because
  `CreateOrderRequest` deliberately carries no Bean Validation constraints (spec 001).

This spec adds one endpoint: **`POST /api/drones`**.

## In Scope

- `POST /api/drones` accepting `{ "name": <string>, "maxCapacityKg": <number> }`.
- On success: HTTP 201 with body `{ "id", "name", "maxCapacityKg" }`.
- Presence/positivity validation on the request: `name` must be non-blank, `maxCapacityKg` must be
  present and strictly greater than zero. A validation failure returns HTTP 400 (not 422 — no
  business rule is violated, the input itself is malformed) with a structured error body.

## Out of Scope

- Updating or deleting a drone.
- A drone-listing (`GET /api/drones`) or single-drone-lookup (`GET /api/drones/{id}`) endpoint.
- Duplicate-name checks or any uniqueness constraint on `name`.
- Authentication and authorization.
- Any change to `POST /api/orders`, `GET /api/drones/{droneId}/orders`, or their frozen
  response/error shapes.
- Removing or altering `data.sql` — this endpoint is additive to it, not a replacement.
- Idempotency, pagination, rate limiting.

## Must NOT Change

- All spec 001 and spec 002 ACs and their tests.
- `OrderResponse`, `CapacityExceededResponse`, `ApiErrorResponse` shapes.
- Existing `ErrorCode` constants (new ones may be added).
- `application.properties` datasource stays implicit; the `annotationProcessorPaths` block in
  `pom.xml`.
- The `contextLoads` smoke test.

## Acceptance Criteria

- **AC1:** Given a valid `name` and a positive `maxCapacityKg`, when `POST /api/drones` is called,
  then the response is HTTP 201 with body `{id, name, maxCapacityKg}`, and the drone is
  retrievable from the repository by the returned `id`.
- **AC2:** Given a blank or missing `name`, when `POST /api/drones` is called, then the response
  is HTTP 400 and no `Drone` row is persisted.
- **AC3:** Given a `maxCapacityKg` that is zero, negative, or missing, when `POST /api/drones` is
  called, then the response is HTTP 400 and no `Drone` row is persisted.
- **AC4:** Given a request body that also includes an `id` field, when the drone is created, then
  the response `id` is server-generated — the client-supplied `id` is ignored, not honoured.

## Technical Constraints

- New `CreateDroneRequest(String name, BigDecimal maxCapacityKg)` DTO in `dto/`, with Bean
  Validation annotations (`@NotBlank` on `name`, `@NotNull @DecimalMin(value = "0.0",
  inclusive = false)` on `maxCapacityKg`) — the first endpoint in the app to need field
  validation.
- New `DroneResponse(Long id, String name, BigDecimal maxCapacityKg)` DTO in `dto/`, with a
  `from(Drone)` factory, mirroring `OrderResponse`.
- A new `DroneService.createDrone(String name, BigDecimal maxCapacityKg)` in `service/`, following
  the existing controller → service → repository layering (`OrderController` and
  `DroneOrderController` both go through `OrderService`; no controller talks to a repository
  directly today).
- Controller method takes `@Valid @RequestBody CreateDroneRequest`. A
  `MethodArgumentNotValidException` handler is added to `GlobalExceptionHandler`, mapped to 400,
  with a new `ErrorCode.INVALID_DRONE_REQUEST`.
- New `DroneController`, mapped at `/api/drones`, separate from `DroneOrderController` (which owns
  the `/{droneId}/orders` sub-resource) and `OrderController` (mapped at `/api/orders`) — keeps
  each controller's mapping root single-purpose, per the existing pattern.

## Test Plan

| AC | Test |
|---|---|
| AC1 | `DroneServiceTest#createsAndPersistsDrone` + `DroneControllerTest#createsDroneReturns201` |
| AC2 | `DroneControllerTest#blankNameReturns400` |
| AC3 | `DroneControllerTest#nonPositiveCapacityReturns400` |
| AC4 | `DroneControllerTest#clientSuppliedIdIsIgnored` |

- `DroneServiceTest`: plain JUnit 5 + Mockito against a mocked repository, following the
  `OrderServiceTest` pattern.
- `DroneControllerTest`: `@SpringBootTest` + MockMvc against real H2, following the same
  non-`@Transactional`, per-test-cleanup pattern as `OrderControllerTest`.

## Definition of Done

- [ ] All four ACs have a passing test, mapped as above.
- [ ] `mvn test` is green, including all prior spec tests and `contextLoads`.
- [ ] Nothing in the diff beyond this spec's scope — in particular no `GET`/`PUT`/`DELETE` for
      drones, no uniqueness check.
- [ ] Nothing in "Must NOT Change" was touched.
- [ ] Spec linked in the PR, with the AC-to-test table in the description.

## Deviations from the raw story

1. **A `DroneService` was added even though the only rule is input validation.** Bean Validation
   at the controller boundary could have handled AC2/AC3 alone, with the controller calling
   `droneRepository.save(...)` directly. A service layer was kept anyway for consistency with the
   existing controller → service → repository layering used by every other endpoint in this
   codebase.
2. **AC4 was added** to close off a client-supplied `id` silently overwriting the generated one —
   the raw story doesn't mention `id` at all, but `@GeneratedValue(strategy = IDENTITY)` combined
   with a naive `Drone` constructor/mapper could accidentally honour it.
