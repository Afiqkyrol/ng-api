# DTO Mapper Standardization Guidelines

## DTO Mapper Structure

All DTO mappers should follow this pattern:

1.  **`toDto(Entity entity, boolean init)` method:**
    *   This method takes an entity and a boolean `init` flag as input.
    *   It should handle `null` entities gracefully by returning `null`.
    *   It maps the basic fields of the entity to the DTO.
    *   The `init` flag is used to control the mapping of related entities. If `init` is `true`, the related entities should be mapped to their respective DTOs. This is to prevent infinite loops and to control the depth of the object graph.
    *   When mapping related entities, the `init` flag should be passed as `false` to avoid mapping their relations.

2.  **`toDto(List<Entity> entityList, boolean init)` method:**
    *   This method takes a list of entities and a boolean `init` flag as input.
    *   It should handle `null` or empty lists gracefully by returning an empty list.
    *   It iterates over the list of entities and calls the `toDto(Entity entity, boolean init)` method for each entity.

## DateTime Timezone Format

When an entity is converted to its DTO, the `DateTime` fields should be converted to the appropriate timezone for the target audience of the application. This ensures that external applications receive timestamps in the expected local time.

A helper class can be used to perform this conversion consistently across all mappers.
