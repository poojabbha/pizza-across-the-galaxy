# CLAUDE.md

## Project
Cosmic Pizza Co. delivery API — Drone and Order entities, Spring Boot 3, Maven, Java 17.

## Build & Test
- Build: `mvn compile`
- Test: `mvn test`
- Run: `mvn spring-boot:run`

## Architecture Conventions
- Layered: controller -> service -> repository
- Entities in `model/`, DTOs in `dto/`, error codes as an enum in `error/`
- Validation and business rules live in the service layer, not the controller
- Use `ResponseStatusException` (or a `@ControllerAdvice`) for error responses

## Spec Driven Development
- Every feature starts as a spec in `specs/`, written from `specs/TEMPLATE.md`
- No implementation code is written until the spec is reviewed and committed on its own
- Every acceptance criterion in the spec maps to at least one test
- PRs must link the spec and include an AC-to-test mapping table