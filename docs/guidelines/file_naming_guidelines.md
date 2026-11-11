# File Naming and Location Guidelines

To keep the codebase consistent, every file is named and placed according to these conventions.

## Modules

The root package is `com.cerouno.mythrift`. Code lives in one of two kinds of module:

| Module | Package | Holds |
|---|---|---|
| Core | `com.cerouno.mythrift.core` | Code every game shares: sign-in, security, users and roles, exceptions, response helpers, constants |
| Game | `com.cerouno.mythrift.games.{game}` | Everything one game owns: its controllers, entities, AI, rules engine and so on |

`{module}` below means either `core` or `games.{game}` (for example `games.ng`).

- A game may use `core`, but `core` never imports from a game, and one game never imports from another.
- If two games need the same code, move it into `core` rather than copying it.
- Each layer folder below exists inside every module that needs it.

## Java Classes

### Entities
- **Format**: `{EntityName}.java`
- **Location**: `com.cerouno.mythrift.{module}.entity`

### DTOs (Data Transfer Objects)
- **Suffix**: Use the `Dto` suffix.
- **Format**: `{EntityName}Dto.java`
- **Location**: `com.cerouno.mythrift.{module}.dto`
- Request and response bodies that don't map to one entity go in `{module}.dto.custom`.

### DTO Mappers
- **Suffix**: Use the `Mapper` suffix.
- **Format**: `{EntityName}Mapper.java`
- **Location**: `com.cerouno.mythrift.{module}.mapper`

### Repositories
- **Suffix**: Use the `Repository` suffix.
- **Format**: `{EntityName}Repository.java`
- **Location**: `com.cerouno.mythrift.{module}.repository`

### Services
- **Interface Suffix**: Use the `Service` suffix.
- **Implementation Suffix**: Use the `ServiceImpl` suffix.
- **Format**:
    - `{Domain}Service.java` (Interface)
    - `{Domain}ServiceImpl.java` (Implementation)
- **Location**:
    - Interface: `com.cerouno.mythrift.{module}.service`
    - Implementation: `com.cerouno.mythrift.{module}.service.implementation`

### Controllers
- **Suffix**: Use the `Controller` suffix.
- **Format**: `{Domain}Controller.java`
- **Location**: `com.cerouno.mythrift.{module}.controller`

### Game Engine
- Rules, prompts, AI clients and other game logic that isn't a service.
- **Location**: `com.cerouno.mythrift.games.{game}.engine`

### Utilities & Helpers
- **Suffix**: Use `Helper` or `Utility`.
- **Format**: `{Purpose}Helper.java`
- **Location**: `com.cerouno.mythrift.{module}.utility`

### Exceptions
- **Suffix**: Use the `Exception` suffix.
- **Format**: `{ExceptionName}Exception.java`
- **Location**: `com.cerouno.mythrift.core.exception`

### Tests
- Same package as the class under test, under `src/test/java`.

## Other Files

### Documentation
- **Shared guidelines**: `docs/guidelines/`, descriptive snake_case names (e.g. `entity_guidelines.md`).
- **Per game**: `docs/games/{game}/`: the design docs and `api.md`, the API contract with the UI.
- **Index**: `docs/README.md`.

### Database migrations
- **Location**: `src/main/resources/db/migration/`
- **Format**: `V{n}__{description}.sql`. All games share one numbering sequence. Never edit a migration that has already been applied.

### Configuration
- **Location**: `src/main/resources/`
- **Format**: `application.properties` (with profiles like `application-dev.properties`).
- Game-specific keys go under `app.{game}.*` (existing ng keys such as `app.story.*` and `app.ai.game.*` keep their names).
