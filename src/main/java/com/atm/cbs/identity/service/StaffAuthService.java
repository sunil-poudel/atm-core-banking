package com.atm.cbs.identity.service;

import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.identity.domain.RefreshToken;
import com.atm.cbs.identity.domain.Role;
import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.identity.repository.RefreshTokenRepository;
import com.atm.cbs.identity.repository.StaffUserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StaffAuthService {

    private final StaffUserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TotpService totpService;

    public StaffAuthService(
            StaffUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TotpService totpService) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.totpService = totpService;
    }

    @Transactional
    public LoginResponse login(String username, String rawPassword, String totpCode) {
        StaffUser user = userRepository
                .findByUsername(username)
                .orElseThrow(() -> new AuthException("Invalid credentials", HttpStatus.UNAUTHORIZED));

        if (!user.isActive()) {
            throw new AuthException("User account is deactivated", HttpStatus.FORBIDDEN);
        }

        if (user.isLocked()) {
            throw new AuthException(
                    "User account is locked due to multiple failed login attempts", HttpStatus.FORBIDDEN);
        }

        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
            user.recordFailedLogin();
            userRepository.save(user);
            throw new AuthException("Invalid credentials", HttpStatus.UNAUTHORIZED);
        }

        if (user.isTotpEnabled()) {
            boolean totpValid = totpService.verifyCode(user.getTotpSecret(), totpCode, Instant.now());
            if (!totpValid) {
                user.recordFailedLogin();
                userRepository.save(user);
                throw new AuthException("Invalid two-factor authentication code", HttpStatus.UNAUTHORIZED);
            }
        }

        user.recordSuccessfulLogin();
        userRepository.save(user);

        List<String> roleNames = user.getRoles().stream().map(Role::getRoleName).toList();
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", user.getUsername());
        claims.put("userId", user.getId());
        claims.put("branchId", user.getBranchId());
        claims.put("roles", roleNames);

        String accessToken = jwtService.generateToken(claims);
        String refreshTokenHash = UUID.randomUUID().toString();
        String familyId = UUID.randomUUID().toString();

        RefreshToken refreshToken = new RefreshToken(
                refreshTokenHash, user.getId(), familyId, Instant.now().plus(7, ChronoUnit.DAYS));
        refreshTokenRepository.save(refreshToken);

        UserSummary summary = new UserSummary(
                user.getId(),
                user.getUsername(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getBranchId(),
                roleNames);

        return new LoginResponse(accessToken, refreshTokenHash, summary);
    }

    @Transactional
    public RefreshResponse rotateRefreshToken(String tokenHash) {
        RefreshToken token = refreshTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new AuthException("Invalid refresh token", HttpStatus.UNAUTHORIZED));

        if (token.isRevoked()) {
            // Token reuse detected! Invalidate entire token family to protect compromised session
            refreshTokenRepository.revokeFamily(token.getFamilyId());
            throw new AuthException(
                    "Reuse of revoked refresh token detected. Session terminated.", HttpStatus.UNAUTHORIZED);
        }

        if (token.getExpiresAt().isBefore(Instant.now())) {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            throw new AuthException("Refresh token has expired", HttpStatus.UNAUTHORIZED);
        }

        // Revoke current token
        token.setRevoked(true);
        refreshTokenRepository.save(token);

        StaffUser user = userRepository
                .findById(token.getUserId())
                .orElseThrow(() -> new AuthException("User no longer exists", HttpStatus.UNAUTHORIZED));

        List<String> roleNames = user.getRoles().stream().map(Role::getRoleName).toList();
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", user.getUsername());
        claims.put("userId", user.getId());
        claims.put("branchId", user.getBranchId());
        claims.put("roles", roleNames);

        String newAccessToken = jwtService.generateToken(claims);
        String newRefreshTokenHash = UUID.randomUUID().toString();

        RefreshToken newRefreshToken = new RefreshToken(
                newRefreshTokenHash,
                user.getId(),
                token.getFamilyId(),
                Instant.now().plus(7, ChronoUnit.DAYS));
        refreshTokenRepository.save(newRefreshToken);

        return new RefreshResponse(newAccessToken, newRefreshTokenHash);
    }

    public record LoginResponse(String accessToken, String refreshToken, UserSummary user) {}

    public record RefreshResponse(String accessToken, String refreshToken) {}

    public record UserSummary(
            Long id,
            String username,
            String firstName,
            String lastName,
            String email,
            Long branchId,
            List<String> roles) {}

    private static class AuthException extends BankingException {
        public AuthException(String message, HttpStatus status) {
            super("ERR_UNAUTHORIZED", "Authentication Failed", message, status);
        }
    }
}
