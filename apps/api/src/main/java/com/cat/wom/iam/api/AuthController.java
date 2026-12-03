package com.cat.wom.iam.api;

import com.cat.wom.iam.application.AuthService;
import com.cat.wom.shared.auth.AuthInterceptor;
import com.cat.wom.shared.auth.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication (POC mock)", description = "Local mock identity. Not a production IdP.")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Mock login; POC only")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request.username(), request.password());
        return new LoginResponse(result.token(), result.expiresAt(), UserResponse.from(result.user()));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(name = "Authorization", required = false) String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            authService.logout(authorization.substring("Bearer ".length()).trim());
        }
    }

    @GetMapping("/me")
    public UserResponse me(@RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) AuthenticatedUser user) {
        return UserResponse.from(user);
    }

    public record LoginRequest(@NotBlank @Size(max = 50) String username,
            @NotBlank @Size(max = 100) String password) {
    }

    public record LoginResponse(String token, LocalDateTime expiresAt, UserResponse user) {
    }

    public record UserResponse(long id, String username, String displayName, String role) {
        static UserResponse from(AuthenticatedUser user) {
            return new UserResponse(user.id(), user.username(), user.displayName(), user.role().name());
        }
    }
}
