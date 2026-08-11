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
