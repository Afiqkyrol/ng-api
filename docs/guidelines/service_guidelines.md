# Service Standardization Guidelines

## Interface-Based Design

All services in this project must be designed with an interface-first approach. This means that for every service, you must create:

1.  **A Service Interface**: This file defines the public contract of the service, outlining the methods that are available to other parts of the application.
2.  **A Service Implementation**: This file contains the concrete implementation of the service interface's logic.

### Rationale

This separation of interface from implementation is crucial for several reasons:
-   **Loose Coupling**: It allows other components to depend on the service's contract (the interface) rather than its specific implementation. This makes it easier to swap out implementations in the future without affecting the rest of the application.
-   **Testability**: It simplifies unit testing by allowing you to mock the service interface when testing components that depend on it.
-   **Clear API Definition**: It provides a clear and concise definition of the service's public API.

### Naming and Location

Please adhere to the naming and location conventions specified in the `file_naming_guidelines.md`:
-   **Interface**: `{Domain}Service.java` located in `com.cerouno.mythrift.{module}.service` (`{module}` is `core` or `games.{game}`)
-   **Implementation**: `{Domain}ServiceImpl.java` located in `com.cerouno.mythrift.{module}.service.implementation`
