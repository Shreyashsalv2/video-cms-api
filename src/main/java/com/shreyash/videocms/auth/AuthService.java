package com.shreyash.videocms.auth;

import com.shreyash.videocms.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/** One admin account, configured through environment variables; its password is only kept as a BCrypt hash. */
@Service
public class AuthService {

    private final String adminUsername;
    private final String adminPasswordHash;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(@Value("${app.admin.username}") String adminUsername,
                       @Value("${app.admin.password}") String adminPassword,
                       PasswordEncoder encoder, JwtService jwt) {
        this.adminUsername = adminUsername;
        this.adminPasswordHash = encoder.encode(adminPassword);
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public Optional<String> login(String username, String password) {
        if (adminUsername.equals(username) && encoder.matches(password, adminPasswordHash)) {
            return Optional.of(jwt.issue(username, "ADMIN"));
        }
        return Optional.empty();
    }
}
