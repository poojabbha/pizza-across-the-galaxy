# Spec: <ID> — <Title>

## Story

As a <role>, I want <capability>, so that <outcome>.

## Baseline

What exists today that this spec builds on, and what the story assumes exists but doesn't. Name
the current endpoints, entities, and response shapes being extended. If something has to be
built before the rule in this spec is even expressible, define it here and treat it as frozen
afterwards.

## In Scope

- The specific behaviour being added or changed.
- Anything that has to be built to make that behaviour expressible.

## Out of Scope

- Adjacent behaviour a reader might reasonably assume is included, stated explicitly so it isn't.
- The wider reading of any ambiguous phrase in the story — say which reading was chosen.
- Concerns deliberately deferred to a later spec.

## Must NOT Change

- Existing tests that must still pass.
- Config, build wiring, and frozen response shapes that this work must not touch.

## Acceptance Criteria

Each AC must be independently testable: a concrete precondition, a single action, and an
outcome observable from outside the code under test. "It is accepted", "works correctly", and
"handles errors gracefully" are not outcomes — name the status code, the body, the persisted
state.

- **AC1:** Given <precondition>, when <action>, then <observable outcome>.
- **AC2:** ...

Where two ACs assert the same thing, say what distinguishes them or delete one. Where an AC
encodes a precedence rule between two checks, construct the case where both checks would fire —
otherwise the test passes while the ordering is broken.

## Technical Constraints

- Which layer owns the logic, and where the types live.
- Numeric/date types where precision or comparison semantics affect a boundary AC.
- Ordering requirements between validations.
- Anything about the test environment that constrains how fixtures work.

## Test Plan

Cover each AC at the layer that owns the behaviour, not all at the outermost layer.

| AC | Test |
|---|---|
| AC1 | `<TestClass>#<testMethod>` |

## Definition of Done

- [ ] Every AC has a passing test, mapped as above.
- [ ] `mvn test` is green, including pre-existing tests.
- [ ] Nothing in the diff that this spec did not ask for.
- [ ] Nothing in "Must NOT Change" was touched.
- [ ] Spec linked in the PR, with the AC-to-test table in the description.

## Deviations from the raw story

For the reflection step: which ACs weren't independently testable as written, what they became,
and what ambiguity was resolved by choosing a reading.
