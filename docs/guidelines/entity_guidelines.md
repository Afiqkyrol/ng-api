# Entity Creation and Modification Guidelines

## Standardization

### New Entity Creation
Whenever a new entity is created, the following must also be created:
1.  **DTO (Data Transfer Object):** A corresponding DTO for the entity.
2.  **DTO Mapper:** A mapper to convert the entity to its DTO and vice-versa.
3.  **Repository:** A repository interface for the entity that extends `JpaRepository`.

### New Field Addition
Whenever a new field is added to an existing entity, make sure to also add the new field to its corresponding DTO and update the DTO Mapper to map the new field.

### Standardized Fields
Whenever a new entity is created, it must include the following standardized fields:
- `id`
- `createdBy`
- `createdAt`
- `maintainBy`
- `maintainAt`

Always set the `@PrePersist` and `@PreUpdate` annotations for these fields, similar to how auditing fields are typically handled in Spring Data JPA.

### Foreign Key (FK) Mapping
When an entity has a relationship with another entity (e.g., `EntityA` has a `status`), the field in the entity should be a direct reference to the related entity object, not its ID.

**Example:**
```java
// Correct
@ManyToOne
@JoinColumn(name = "status_id")
private AnotherEntity status;

// Incorrect
private Long status_id;
```

The database column name should be specified in the `@JoinColumn` annotation with an `_id` suffix (e.g., `status_id`).

## DateTime Timezone Format
When persisting date/time into the database, the timezone must always be in **UTC**. This is to ensure that the database has a standardized timezone.

### Timestamp Management
Do not use database-level default timestamps like `columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP"` or `columnDefinition = "TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"` for the `createdAt` and `maintainAt` fields. These will conflict with the `@PrePersist` and `@PreUpdate` annotations, which are used to manage these fields at the application level.
