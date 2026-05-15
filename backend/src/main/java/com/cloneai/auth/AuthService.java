package com.cloneai.auth;

import com.cloneai.common.config.AppProperties;
import com.cloneai.common.domain.*;
import com.cloneai.common.exception.ApiException;
import com.cloneai.common.security.AuthenticatedUser;
import com.cloneai.common.security.JwtService;
import com.cloneai.common.util.EntityFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    private final AppProperties properties;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            Clock clock,
            AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.clock = clock;
        this.properties = properties;
    }

    public Session register(AuthDtos.RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already exists");
        }

        User user = EntityFactory.init(new User(), clock);
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        return createSession(user);
    }

    public Session login(AuthDtos.LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "User is not active");
        }

        return createSession(user);
    }

    public Session refresh(String refreshToken) {
        String tokenHash = sha256(refreshToken);
        RefreshToken token = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (token.getRevokedAt() != null || token.getExpiresAt().isBefore(OffsetDateTime.now(clock))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        token.setRevokedAt(OffsetDateTime.now(clock));
        refreshTokenRepository.save(token);
        return createSession(token.getUser());
    }

    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(sha256(refreshToken)).ifPresent(token -> {
            token.setRevokedAt(OffsetDateTime.now(clock));
            refreshTokenRepository.save(token);
        });
    }

    public AuthDtos.MeResponse me(AuthenticatedUser authenticatedUser) {
        User user = userRepository.findById(authenticatedUser.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return new AuthDtos.MeResponse(user.getId(), user.getEmail(), user.getFullName());
    }

    private Session createSession(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail());
        String refreshPlain = UUID.randomUUID() + "." + UUID.randomUUID();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setId(UUID.randomUUID());
        refreshToken.setUser(user);
        refreshToken.setTokenHash(sha256(refreshPlain));
        refreshToken.setCreatedAt(OffsetDateTime.now(clock));
        refreshToken.setExpiresAt(OffsetDateTime.now(clock).plusDays(properties.jwt().refreshTokenDays()));
        refreshTokenRepository.save(refreshToken);

        return new Session(
                accessToken,
                refreshPlain,
                new AuthDtos.MeResponse(user.getId(), user.getEmail(), user.getFullName())
        );
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public record Session(String accessToken, String refreshToken, AuthDtos.MeResponse user) {
    }
}
