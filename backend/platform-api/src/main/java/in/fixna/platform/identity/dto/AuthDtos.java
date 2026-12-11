package in.fixna.platform.identity.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import in.fixna.platform.identity.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * HTTP contracts for the shared identity endpoints. The {@code user} view
 * intentionally matches the frontend {@code AuthUser} shape
 * ({@code id, name, email, createdAt}); the access token is returned
 * additionally so API clients can authenticate subsequent calls.
 */
public final class AuthDtos {

    private AuthDtos() {}

    @Data
    @NoArgsConstructor
    public static class SignupRequest {
        @NotBlank(message = "Name is required.")
        @Size(max = 120)
        private String name;

        @NotBlank(message = "Email is required.")
        @Email(message = "Invalid email format.")
        @Size(max = 320)
        private String email;

        @NotBlank(message = "Password is required.")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters.")
        private String password;
    }

    @Data
    @NoArgsConstructor
    public static class LoginRequest {
        @NotBlank(message = "Email is required.")
        @Email(message = "Invalid email format.")
        @Size(max = 320)
        private String email;

        @NotBlank(message = "Password is required.")
        private String password;
    }

    /** Safe user view — never exposes passwordHash/googleId. */
    public record UserView(UUID id, String name, String email, OffsetDateTime createdAt) {
        public static UserView of(User user) {
            return new UserView(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
        }
    }

    @Data
    @AllArgsConstructor
    public static class AuthResponse {
        private boolean ok;
        private UserView user;
        private String accessToken;
        private String tokenType;
        private String message;
    }
}
