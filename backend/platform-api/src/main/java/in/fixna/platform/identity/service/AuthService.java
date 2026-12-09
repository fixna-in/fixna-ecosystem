package in.fixna.platform.identity.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.fixna.platform.identity.auth.JwtService;
import in.fixna.platform.identity.model.User;
import in.fixna.platform.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;

/**
 * Shared identity authentication. Passwords are verified/hashed with the
 * platform {@link PasswordEncoder} (BCrypt from fixna-platform-common) —
 * never stored or compared in plaintext.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public record AuthOutcome(User user, String accessToken) {}

    @Transactional
    public AuthOutcome register(String name, String email, String rawPassword, String product) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new IllegalArgumentException("Email is already registered.");
        }
        User user = User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .build();
        User saved = userRepository.save(user);
        return new AuthOutcome(saved, jwtService.issueAccessToken(saved.getId(), saved.getEmail(), product));
    }

    public AuthOutcome authenticate(String email, String rawPassword, String product) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password."));
        if (user.getPasswordHash() == null || !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password.");
        }
        return new AuthOutcome(user, jwtService.issueAccessToken(user.getId(), user.getEmail(), product));
    }

    @Transactional
    public AuthOutcome processGoogleOAuth(String googleId, String email, String name, String product) {
        Optional<User> existingByGoogle = userRepository.findByGoogleId(googleId);
        if (existingByGoogle.isPresent()) {
            User user = existingByGoogle.get();
            return new AuthOutcome(user, jwtService.issueAccessToken(user.getId(), user.getEmail(), product));
        }
        Optional<User> existingByEmail = userRepository.findByEmail(email);
        User user;
        if (existingByEmail.isPresent()) {
            user = existingByEmail.get();
            user.setGoogleId(googleId);
            user = userRepository.save(user);
        } else {
            user = userRepository.save(User.builder()
                    .name(name).email(email).googleId(googleId).passwordHash(null).build());
        }
        return new AuthOutcome(user, jwtService.issueAccessToken(user.getId(), user.getEmail(), product));
    }
}
