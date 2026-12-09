package in.fixna.platform.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import in.fixna.platform.identity.auth.JwtService;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;
import in.fixna.platform.identity.service.AuthService;

/** Unit tests: passwords must be BCrypt-hashed, never stored in plaintext. */
class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final AuthService service = new AuthService(users, encoder, mock(JwtService.class));

    @Test
    void registerHashesPasswordAndIssuesOutcome() {
        when(users.findByEmail("a@b.in")).thenReturn(Optional.empty());
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        var outcome = service.register("Ada", "a@b.in", "correct-horse-9", "platform");

        assertThat(outcome.user().getPasswordHash()).isNotEqualTo("correct-horse-9");
        assertThat(encoder.matches("correct-horse-9", outcome.user().getPasswordHash())).isTrue();
    }

    @Test
    void authenticateRejectsWrongPassword() {
        User stored = User.builder().name("Ada").email("a@b.in")
                .passwordHash(encoder.encode("correct-horse-9")).build();
        when(users.findByEmail("a@b.in")).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> service.authenticate("a@b.in", "wrong-password", "platform"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid email or password.");
    }

    @Test
    void duplicateEmailRejected() {
        when(users.findByEmail("a@b.in")).thenReturn(Optional.of(User.builder().build()));
        assertThatThrownBy(() -> service.register("Ada", "a@b.in", "correct-horse-9", "platform"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already registered");
    }
}
