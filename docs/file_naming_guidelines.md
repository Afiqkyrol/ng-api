# File Naming and Location Standardization Guidelines

To maintain consistency and readability across the project, all files should be named and located according to the following conventions.

## Java Classes

### Entities
- **Format**: `{EntityName}.java`
- **Location**: `com.example.project.entity`

### DTOs (Data Transfer Objects)
- **Suffix**: Use the `Dto` suffix.
- **Format**: `{EntityName}Dto.java`
- **Location**: `com.example.project.dto`

### DTO Mappers
- **Suffix**: Use the `Mapper` suffix.
- **Format**: `{EntityName}Mapper.java`
- **Location**: `com.example.project.mapper`

### Repositories
- **Suffix**: Use the `Repository` suffix.
- **Format**: `{EntityName}Repository.java`
- **Location**: `com.example.project.repository`

### Services
- **Interface Suffix**: Use the `Service` suffix.
- **Implementation Suffix**: Use the `ServiceImpl` suffix.
- **Format**:
    - `{Domain}Service.java` (Interface)
    - `{Domain}ServiceImpl.java` (Implementation)
- **Location**:
    - Interface: `com.example.project.service`
    - Implementation: `com.example.project.service.implementation`

### Controllers
- **Suffix**: Use the `Controller` suffix.
- **Format**: `{Domain}Controller.java`
- **Location**: `com.example.project.controller`

### Utilities & Helpers
- **Suffix**: Use `Helper` or `Utility`.
- **Format**: `{Purpose}Helper.java`
- **Location**: `com.example.project.util`

### Exceptions
- **Suffix**: Use the `Exception` suffix.
- **Format**: `{ExceptionName}Exception.java`
- **Location**: `com.example.project.exception`

## Other Files

### Documentation
- **Location**: `docs/`
- **Format**: Descriptive name in markdown format (e.g., `entity_guidelines.md`).

### Configuration
- **Location**: `src/main/resources/`
- **Format**: `application.properties` (with profiles like `application-dev.properties`).
