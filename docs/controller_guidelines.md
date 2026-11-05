# Controller Standardization Guidelines

## Request Handling

All incoming JSON requests to a controller must be wrapped in a `RequestDto<{DtoClassName}>`. The reference name for this parameter in the controller method must be `request`.

**Example:**
```java
import com.example.project.dto.RequestDto; // Assuming RequestDto is in this package
import com.example.project.dto.LoginDto;   // Assuming LoginDto is in this package
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody RequestDto<LoginDto> request) {
        // ...
    }
}
```

In this example, the login request payload is wrapped in a `RequestDto<LoginDto>`, and the parameter is named `request`.

## Response Handling

If the controller method returns a JSON response, the return type must be `ResponseEntity<?>`. The response should be constructed using a `ResponseBuilder.success()` method (or similar utility) to ensure a consistent response format across the API.

**Example:**
```java
import com.example.project.constant.AppConstants; // Assuming AppConstants is in this package
import com.example.project.util.ResponseBuilder;   // Assuming ResponseBuilder is in this package
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody RequestDto<LoginDto> request) {
        String token = // ... logic to get token
        return ResponseBuilder.success(AppConstants.SUCCESS_MSG, token);
    }
}
```

This ensures that all successful responses have a standardized structure, including a message and the data payload.
