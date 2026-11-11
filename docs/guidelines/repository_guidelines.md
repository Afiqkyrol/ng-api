# Repository Standardization Guidelines

When defining queries in a repository, adhere to the following conventions:

## Naming Convention for Derived Query Methods

Always prefer using Spring Data JPA's derived query methods based on naming conventions as the first option for simple queries. These methods are clear, concise, and easy to read.

**Example:**

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByUsername(String username);
    boolean existsByEmail(String email);
}
```

## Custom Queries with `@Query` Annotation

If a query becomes too complex to express using derived query methods, or if you need to use JPQL or native SQL, then use the `@Query` annotation as a second option.

**Example:**

```java
public interface MyEntityRepository extends JpaRepository<MyEntity, Long> {
    @Query("SELECT e FROM MyEntity e WHERE e.someField = :value ORDER BY e.anotherField DESC")
    List<MyEntity> findComplexQuery(@Param("value") String value);
}
```

This approach ensures that the repository interfaces remain clean and readable, with custom queries used only when necessary.
