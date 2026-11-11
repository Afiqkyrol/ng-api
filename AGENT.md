# Agent Instructions

This API hosts several games (see `docs/README.md`). Before performing any task, read:

1.  **`docs/README.md`**: What the project is, the code layout (`core` plus one package per game) and how to add a game.
2.  **`docs/guidelines/entity_guidelines.md`**: Standards for creating and modifying entities, including DTOs, mappers, and standardized fields.
3.  **`docs/guidelines/dto_mapper_guidelines.md`**: The structure of DTO mappers and the timezone conversion rules for `DateTime` fields.
4.  **`docs/guidelines/controller_guidelines.md`**: Standardized controller request and response handling.
5.  **`docs/guidelines/repository_guidelines.md`**: Conventions for defining repository queries.
6.  **`docs/guidelines/file_naming_guidelines.md`**: Naming conventions and where every file goes, per module.
7.  **`docs/guidelines/service_guidelines.md`**: The use of interfaces for all services.

When working on a game, also read its docs in `docs/games/{game}/` (for Novel Game: `docs/games/ng/`, with the API contract in `api.md`).

Adhering to these guidelines is crucial for maintaining a consistent and high-quality codebase.

## Task Logging
After making any changes to the code, you must log the task and the changes made in the `AGENT_LOG.md` file. The log entry should include the date and time of the change.
