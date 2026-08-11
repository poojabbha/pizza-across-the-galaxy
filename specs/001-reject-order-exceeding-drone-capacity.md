# Spec: 001 — Reject Order Exceeding Drone Capacity

## Story

As a dispatch operator, I want the system to reject a delivery order when its total weight
exceeds the assigned drone's maximum cargo capacity, so that we never send a drone on a route it
physically cannot complete.

## Baseline

The repository is a bare Spring Initializr scaffold. At the time of writing it contains
`CosmicPizzaApiApplication`, an `application.properties` holding only `spring.application.name`,
and a single `contextLoads` smoke test. There is **no** `Drone` entity, `Order` entity,
repository, service, controller, or order-creation endpoint.

This matters because the raw story is phrased as a change to an existing system ("no change to
the *existing* successful-order response shape"). No such shape exists to preserve. This spec
therefore treats the following as the minimum baseline that must be built for the capacity rule
to be expressible at all, and freezes it going forward:

- `Drone` (`id`, `name`, `maxCapacityKg`) and `Order` (`id`, `droneId`, `weightKg`,
  `customerName`) as JPA entities.
- `POST /api/orders` accepting `{ "droneId": <id>, "weightKg": <number>, "customerName": <string> }`.
- On success: **HTTP 201** with body `{ "id", "droneId", "weightKg", "customerName" }`.

Once merged, that success shape is the frozen contract referenced by "must not change" below.
Drones are created directly through the repository in test fixtures — no drone-provisioning
endpoint is in scope.

## In Scope

- Validating a submitted order's `weightKg` against the assigned drone's `maxCapacityKg` at
  order-creation time.
- Returning a structured 422 error response when the order exceeds capacity.
- Returning a 404 when the referenced drone does not exist, including when the order would also
  be over capacity.
- The capacity limit is inclusive — an order exactly equal to `maxCapacityKg` is accepted.
- The minimum baseline described above, and nothing beyond it.

## Out of Scope

- Changing how drones are provisioned or their `maxCapacityKg` is configured.
- Automatically re-routing a rejected order to a different drone.
- Order-listing and drone-listing endpoints (`GET` of any kind) — that is Story B.
- **Cumulative capacity.** The check compares a single order's `weightKg` against
  `maxCapacityKg`. It does not sum the weights of orders already assigned to that drone. A drone
  with capacity 5kg may hold ten separate 4kg orders under this spec.
- **Validation of weight beyond the capacity rule.** Zero, negative, null, and absurdly large
  `weightKg` values are not specified here; whatever Bean Validation or framework default occurs
  is acceptable and untested by this spec.
- Drone availability or state — maintenance, in-flight, battery, already-dispatched.
- Updating or cancelling an existing order, and therefore re-running the capacity check on
  update. Creation only.
- Unit conversion (lbs, grams) and any rounding policy beyond the numeric type fixed below.
- Authentication and authorization on the endpoint.
- Idempotency, pagination, rate limiting.
- Database migrations. The in-memory H2 schema continues to be derived from entity mappings.

## Must NOT Change

- The existing `contextLoads` smoke test must still pass.
- `application.properties` must keep the datasource implicit — no `spring.datasource.*` keys, no
  explicit `ddl-auto`.
- The `annotationProcessorPaths` block in `pom.xml`. Any new annotation processor must be added
  *inside* it, never as a bare dependency.
- Spring Boot 3.5.16, Java 17, and the `com.example.cosmicpizzaapi` base package.
- Once this spec is merged: the 201 success response shape defined under Baseline.

## Acceptance Criteria

- **AC1:** Given a drone with `maxCapacityKg` 5, when an order of 6kg is submitted for that
  drone, then the response is HTTP 422 with error code `ORDER_EXCEEDS_DRONE_CAPACITY`, and no
  `Order` row is persisted.
- **AC2:** Given that drone, when an order of exactly 5kg is submitted, then the response is
  HTTP 201, the body matches the success shape with `weightKg` 5, and the order is retrievable
  from the repository by the returned `id`.
- **AC3:** Given that drone, when an order of 4kg is submitted, then the response is HTTP 201
  and the body matches the success shape with `weightKg` 4 — identical handling to AC2, with the
  weight strictly under the limit rather than at it.
- **AC4:** Given a rejected order, then the 422 response body is exactly:
  ```json
  {
    "errorCode": "ORDER_EXCEEDS_DRONE_CAPACITY",
    "maxCapacityKg": 5,
    "submittedWeightKg": 6
  }
  ```
  `maxCapacityKg` and `submittedWeightKg` are JSON numbers and must be asserted numerically, so
  that both `5` and `5.0` satisfy the assertion.
- **AC5:** Given a `droneId` that does not exist, when an order is submitted **whose weight
  would exceed every drone's capacity** (e.g. 6kg), then the response is HTTP 404 and the body
  does not contain `ORDER_EXCEEDS_DRONE_CAPACITY` — the missing drone is reported in preference
  to the capacity violation.

## Technical Constraints

- The capacity check lives in the service layer (`OrderService`), not the controller, per
  CLAUDE.md.
- Layering is controller → service → repository. Entities in `model/`, DTOs in `dto/`, the error
  code enum in `error/`.
- Error responses use a dedicated `ErrorCode` enum, not raw strings.
- HTTP mapping is centralised in a `@ControllerAdvice`, so the controller does not build error
  bodies itself. 422 is `HttpStatus.UNPROCESSABLE_ENTITY`.
- The drone-existence check must run and short-circuit **before** the capacity check, so an
  unknown drone can never fall through to a 422. AC5 is the regression test for this ordering.
- `weightKg` and `maxCapacityKg` are `BigDecimal`, compared with `compareTo(...) <= 0` for the
  inclusive limit. Not `double` — binary floating point makes the AC2 boundary case
  representation-dependent, and `equals` on `BigDecimal` would make 5 ≠ 5.0.
- Because H2 is `create-drop` per JVM, every test seeds its own drone; no test may depend on
  data left by another.

## Test Plan

The capacity rule is a service-layer concern and the status codes and JSON are a web-layer
concern, so the ACs are covered at the layer that actually owns each behaviour.

| AC | Test |
|---|---|
| AC1 | `OrderServiceTest#rejectsOrderOverCapacity` (throws, nothing saved) + `OrderControllerTest#overCapacityReturns422` |
| AC2 | `OrderServiceTest#acceptsOrderAtExactCapacity` + `OrderControllerTest#atCapacityReturns201` |
| AC3 | `OrderServiceTest#acceptsOrderUnderCapacity` |
| AC4 | `OrderControllerTest#rejectionBodyIncludesErrorCodeAndWeights` |
| AC5 | `OrderControllerTest#unknownDroneReturns404NotCapacityError` |

- `OrderServiceTest`: plain JUnit 5 + Mockito against a mocked repository. No Spring context.
- `OrderControllerTest`: MockMvc, asserting status and JSON body.
- AC1's "no row persisted" is asserted in the service test via `verify(orderRepository, never()).save(any())`.

## Definition of Done

- [ ] All five ACs have a passing test, mapped as in the table above.
- [ ] `.\mvnw.cmd test` is green, including `contextLoads`.
- [ ] Nothing in the diff that this spec did not ask for — in particular no `GET` endpoints, no
      cumulative-capacity logic, no drone-provisioning endpoint.
- [ ] Nothing in "Must NOT Change" was touched.
- [ ] Spec linked in the PR, with the AC-to-test table in the description.

## Deviations from the raw story

Recorded for the reflection step — what the story left unverifiable, and what changed:

1. **AC2 and AC3 were not independently testable.** "It is accepted" and "accepted normally"
   name no observable outcome, and with no existing endpoint there was no implied default. Both
   now assert HTTP 201, the success body, and retrievability. AC3 additionally states what
   distinguishes it from AC2 (strictly under vs. at the limit), since otherwise the two ACs are
   the same assertion and one of them is dead weight.
2. **AC5 was not independently testable as a precedence rule.** "Returns 404, not a capacity
   error" would pass trivially for an unknown drone carrying a *light* order, while the
   short-circuit was actually broken. It now requires an over-capacity weight against the unknown
   drone, so the test fails if the checks run in the wrong order.
3. **AC1 gained "no `Order` row is persisted."** "Rejected" otherwise permits saving the order
   and returning 422, which would satisfy the letter of the story and still dispatch an
   impossible route.
4. **Cumulative capacity was made explicitly out of scope.** "Its total weight" in the story can
   be read as the order's own weight or the drone's total assigned load. The ACs only ever
   exercise one order at a time, so the narrow reading was chosen and written down rather than
   left to the implementer.
5. **A Baseline section was added** because the story's "no change to the existing response
   shape" and "no changes to the `Drone` or `Order` entity schemas" both refer to things that do
   not exist in this repository.
6. **No new ACs were added.** The rule about weight validation, drone state, and updates could
   each justify one; they are listed as out of scope instead so the diff stays reviewable
   against the original five.

---

# Spec: 002 — List Orders Assigned to a Drone

Story B, the stretch goal. Kept in this file after spec 001 by request; it is a separate,
independently implementable and reviewable unit of work.

## Story

As a fleet manager, I want to retrieve all delivery orders assigned to a specific drone, so that
I can review its workload without cross-referencing every order manually.

## Baseline

Spec 001 is implemented and merged. The repository now contains:

- `Drone` (`id`, `name`, `maxCapacityKg`) and `Order` (`id`, `droneId`, `weightKg`,
  `customerName`); `Order` maps to table `orders`, and `droneId` is a plain column, not a
  `@ManyToOne` association.
- `DroneRepository` and `OrderRepository`, both bare `JpaRepository` interfaces with no derived
  query methods.
- `POST /api/orders` — the only endpoint. **No `GET` endpoint of any kind exists yet.**
- `OrderResponse(id, droneId, weightKg, customerName)`, frozen by spec 001, plus
  `OrderResponse.from(Order)`.
- `ErrorCode.DRONE_NOT_FOUND`, `DroneNotFoundException`, and a `GlobalExceptionHandler` that
  already maps that exception to **404** with body `{"errorCode":"DRONE_NOT_FOUND"}`.

That last point matters: the 404 path required by AC3 is already built and tested. This spec
reuses it rather than adding a second not-found mechanism.

This spec adds one endpoint: **`GET /api/drones/{droneId}/orders`**, returning a bare JSON array.

## In Scope

- A derived repository query returning the orders whose `droneId` matches the requested drone.
- `GET /api/drones/{droneId}/orders` returning HTTP 200 with a JSON array of the frozen
  `OrderResponse` shape.
- Returning an empty array for a drone that exists but has no orders.
- Returning 404, via the existing `DroneNotFoundException`, for a drone that does not exist.

## Out of Scope

- Pagination, sorting, and filtering of the returned list (by weight, customer, or anything else).
- **Aggregates.** "Review its workload" could imply a total weight, a remaining-capacity figure,
  or an order count in the payload. None are included; the response is a plain array of orders.
- Any change to `POST /api/orders` or the spec 001 capacity rule.
- Order status, delivery state, or scheduling.
- A drone-listing endpoint, a single-order `GET`, and any endpoint beyond the one named above.
- Converting `Order.droneId` into a JPA association, and any related fetch-strategy or N+1
  tuning.
- Authentication, authorization, caching, and rate limiting.
- A response envelope or metadata wrapper.

## Must NOT Change

- All five spec 001 ACs and their seven tests must still pass, unmodified.
- The `OrderResponse` shape frozen by spec 001 — this spec reuses it and must not reorder,
  rename, or extend its fields.
- `CapacityExceededResponse`, and the existing `ErrorCode` constants. New constants may be added;
  existing ones must not be renamed or removed.
- The status codes and body of `POST /api/orders` (201 / 422 / 404).
- `application.properties` — the datasource stays implicit.
- The `annotationProcessorPaths` block in `pom.xml`.
- The `contextLoads` smoke test.

## Acceptance Criteria

- **AC1:** Given a drone with three orders assigned **and a second drone with its own orders**,
  when I request the first drone's orders, then the response is HTTP 200 containing exactly that
  drone's three orders and none belonging to the second drone. The comparison is
  order-independent — see the ordering constraint below.
- **AC2:** Given a drone that exists with no orders assigned, when I request its orders, then the
  response is HTTP 200 with body exactly `[]` — not 404, and not an error.
- **AC3:** Given a `droneId` that does not exist, when I request its orders, then the response is
  HTTP 404 with body `{"errorCode":"DRONE_NOT_FOUND"}` — specifically not HTTP 200 with an empty
  array.
- **AC4:** Given a drone with orders, then each element of the returned array carries the frozen
  `OrderResponse` fields — `id`, `droneId`, `weightKg`, `customerName` — with `weightKg` asserted
  numerically so that both `4` and `4.000` satisfy the assertion.

## Technical Constraints

- `OrderRepository` gains a derived query `List<Order> findByDroneId(Long droneId)`. No JPQL, no
  `@Query`.
- **The drone-existence check cannot be inferred from the order query.** `findByDroneId` returns
  an empty list both for a drone with no orders and for a drone that does not exist, so AC2 and
  AC3 are indistinguishable without an explicit `droneRepository.existsById(...)` (or `findById`)
  check first. That check runs before the order query and throws `DroneNotFoundException`. This is
  the same short-circuit shape as spec 001's AC5.
- The existence check lives in `OrderService`, not the controller — it is a business rule.
- Reuse `DroneNotFoundException` and the existing `GlobalExceptionHandler` mapping. Do not add a
  second not-found exception or a controller-local error body.
- Reuse `OrderResponse.from(Order)` for mapping. No new response DTO.
- The service method is annotated `@Transactional(readOnly = true)`.
- **List ordering is unspecified.** No `ORDER BY` is required and none may be assumed; tests must
  assert membership order-independently (`containsExactlyInAnyOrder`), so the ACs do not silently
  freeze an incidental database ordering.
- The controller for the `/api/drones/{droneId}/orders` path is separate from `OrderController`,
  which is mapped at `/api/orders`.

## Test Plan

| AC | Test |
|---|---|
| AC1 | `OrderServiceTest#returnsOnlyOrdersAssignedToRequestedDrone` + `DroneOrderControllerTest#returnsAllOrdersForDrone` |
| AC2 | `DroneOrderControllerTest#droneWithNoOrdersReturnsEmptyList` |
| AC3 | `OrderServiceTest#unknownDroneThrowsDroneNotFound` + `DroneOrderControllerTest#unknownDroneReturns404` |
| AC4 | `DroneOrderControllerTest#returnedOrdersIncludeWeightAndCustomerName` |

- `OrderServiceTest`: existing class, extended. JUnit 5 + Mockito against mocked repositories.
  AC1's isolation assertion at this layer verifies the service queries by `droneId` rather than
  calling `findAll()`.
- `DroneOrderControllerTest`: new class, `@SpringBootTest` + MockMvc against real H2, following the
  same non-`@Transactional`, seed-in-`@BeforeEach` pattern as `OrderControllerTest`, so committed
  state is what gets asserted.
- AC1's controller test seeds two drones so that a `findAll()` implementation fails it.

## Definition of Done

- [ ] Every AC has a passing test, mapped as above.
- [ ] `mvn test` is green, including all seven spec 001 tests and `contextLoads`.
- [ ] Nothing in the diff that this spec did not ask for — in particular no pagination, no
      aggregate fields, no second not-found mechanism, no change to `OrderResponse`.
- [ ] Nothing in "Must NOT Change" was touched.
- [ ] Spec linked in the PR, with the AC-to-test table in the description.

## Deviations from the raw story

1. **AC1 was the weak one — it did not test isolation.** "Given a drone with three orders
   assigned, when I request that drone's orders, then all three are returned" is satisfied by an
   implementation that returns *every* order in the database, because the obvious fixture only
   populates one drone. It now requires a second drone with its own orders and asserts the
   response excludes them, so `findAll()` fails the test. This is the Story B counterpart of spec
   001's AC5 problem: the original wording tested the happy path of a rule whose failure mode
   lives elsewhere.
2. **AC2 and AC3 gained explicit status codes and bodies.** "An empty list is returned, not an
   error" and "the system returns 404" left the pair mutually ambiguous, and they are the two
   halves of one decision — an empty result means 200 for an existing drone and 404 for a missing
   one. Both now pin the status and the exact body, and AC3 states the wrong answer it is
   guarding against (200 + `[]`), since that is what the natural one-query implementation
   produces.
3. **AC4 was not independently testable.** "Includes its weight and customer name" names no field
   identifiers and no types. It now points at the `OrderResponse` shape frozen by spec 001 and
   requires numeric comparison for `weightKg`, so a `4` vs `4.000` serialization difference does
   not decide the test.
4. **List ordering was made explicitly unspecified.** "All three are returned" says nothing about
   sequence. Left alone, the first implementation's incidental ordering would get baked into a
   brittle assertion and then be treated as contract. Out of scope, with order-independent
   assertions mandated.
5. **Aggregates were ruled out.** "Review its workload" is the kind of phrase that invites a
   total-weight or remaining-capacity field nobody asked for. Named in Out of Scope rather than
   left to judgement.
6. **No new ACs were added,** and the 404 path reuses spec 001's existing exception and handler
   rather than introducing a parallel mechanism.
