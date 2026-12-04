package it.itsincom.service;

import it.itsincom.persistence.entity.User;
import it.itsincom.persistence.repository.UserRepository;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class UserService {
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_BCRYPT_PASSWORD_BYTES = 72;
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public Optional<String> registration(String username, String email, String password) {
        if (username == null || username.trim().length() < 3 || username.trim().length() > 50) {
            return Optional.of("invalid_username");
        }

        if (email == null || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            return Optional.of("invalid_email");
        }

        if (password == null
                || password.length() < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_PASSWORD_BYTES) {
            return Optional.of("invalid_password");
        }

        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(normalizedEmail)) {
            return Optional.of("email_already_exists");
        }

        if (userRepository.existsByUsername(normalizedUsername)) {
            return Optional.of("username_already_exists");
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(BcryptUtil.bcryptHash(password));
        user.setRole("USER");
        user.setActive(true);
        userRepository.persist(user);

        return Optional.empty();
    }

    public Optional<User> authenticate(String identifier, String password) {
        if (identifier == null || identifier.trim().isEmpty() || password == null || password.isEmpty()) {
            return Optional.empty();
        }

        User user = userRepository.findByIdentifier(identifier.trim());
        if (user == null || !user.isActive() || !BcryptUtil.matches(password, user.getPasswordHash())) {
            return Optional.empty();
        }

        return Optional.of(user);
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User findById(int id) {
        return userRepository.findById(id);
    }

    public String createToken(User user) {
        return Jwt.issuer("spotibyle")
                .subject(Integer.toString(user.getId()))
                .upn(user.getEmail())
                .groups(Set.of(user.getRole()))
                .expiresIn(TOKEN_LIFETIME)
                .sign();
    }
}
