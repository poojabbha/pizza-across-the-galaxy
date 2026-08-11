# Spec: 001 — Reject Order Exceeding Drone Capacity

## Story
As a dispatch operator, I want the system to reject a delivery order when its total
weight exceeds the assigned drone's maximum cargo capacity, so that we never send a
drone on a route it physically cannot complete.

## In Scope
- Validating a submitted order's `weightKg` against the assigned drone's `maxCapacityKg` at order-creation time
- Returning a structured 422 error response when the order exceeds capacity
- Returning a 404 when the referenced drone does not exist
- The capacity limit is inclusive — an order exactly equal to `maxCapacityKg` is accepted

## Out of Scope
- Changing how drones are provisioned or their `maxCapacityKg` is configured
- Changing the existing successful-order response shape (field names/types must stay as-is)
- Automatically re-routing a rejected order to a different drone
- Any change to order-listing or drone-listing endpoints

## Acceptance Criteria
- AC1: Given a drone with max capacity 5kg, when an order of 6kg is submitted for
  that drone, then it is rejected with error code `ORDER_EXCEEDS_DRONE_CAPACITY` and
  HTTP 422.
- AC2: Given the same drone, when an order of exactly 5kg is submitted, then it is
  accepted (the limit is inclusive).
- AC3: Given the same drone, when an order of 4kg is submitted, then it is accepted
  normally.
- AC4: Given a rejected order, then the response body includes the error code, the
  drone's max capacity, and the submitted order weight, using the following shape:
  ```json
  {
    "errorCode": "ORDER_EXCEEDS_DRONE_CAPACITY",
    "maxCapacityKg": 5,
    "submittedWeightKg": 6
  }
  ```
- AC5: Given a reference to a drone that doesn't exist, then the system returns 404,
  not a capacity error.

## Technical Constraints
- The capacity check lives in the service layer (`OrderService`), not the controller
- Error responses use a dedicated `ErrorCode` enum, not raw strings, to avoid typos across the codebase
- The drone-existence check (AC5) must run and short-circuit *before* the capacity check, so an unknown drone never falls through to a 422
- No changes to the `Drone` or `Order` entity schemas
- No changes to the JSON shape of a successful order-creation response

## Test Plan
| AC | Test |
|---|---|
| AC1 | `OrderControllerTest#rejectsOrderOverCapacity` |
| AC2 | `OrderControllerTest#acceptsOrderAtExactCapacity` |
| AC3 | `OrderControllerTest#acceptsOrderUnderCapacity` |
| AC4 | `OrderControllerTest#rejectionBodyIncludesErrorCodeAndWeights` |
| AC5 | `OrderControllerTest#unknownDroneReturns404NotCapacityError` |

## Definition of Done
- [ ] All ACs have a passing test
- [ ] No unrelated changes
- [ ] Spec linked in PR
