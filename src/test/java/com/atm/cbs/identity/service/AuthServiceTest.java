package com.atm.cbs.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.identity.domain.RefreshToken;
import com.atm.cbs.identity.domain.Role;
import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.identity.repository.RefreshTokenRepository;
import com.atm.cbs.identity.repository.StaffUserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private StaffUserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private TotpService totpService;

    private StaffAuthService authService;

    @BeforeEach
    void setUp() {
        authService =
                new StaffAuthService(userRepository, refreshTokenRepository, passwordEncoder, jwtService, totpService);
    }

    @Test
    @DisplayName("Should successfully authenticate staff with valid credentials and TOTP")
    void testSuccessfulLogin() {
        StaffUser user = new StaffUser();
        user.setId(10L);
        user.setUsername("priya.teller");
        user.setPasswordHash("hashed_pwd");
        user.setTotpEnabled(true);
        user.setTotpSecret("SECRET");
        Role tellerRole = new Role("ROLE_TELLER", "Teller role");
        user.setRoles(Set.of(tellerRole));

        when(userRepository.findByUsername("priya.teller")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashed_pwd")).thenReturn(true);
        when(totpService.verifyCode(eq("SECRET"), eq("123456"), any(Instant.class)))
                .thenReturn(true);
        when(jwtService.generateToken(any())).thenReturn("jwt_access_token");

        var response = authService.login("priya.teller", "password123", "123456");

        assertThat(response.accessToken()).isEqualTo("jwt_access_token");
        assertThat(response.user().username()).isEqualTo("priya.teller");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("Should reject login when password mismatch")
    void testPasswordMismatch() {
        StaffUser user = new StaffUser();
        user.setUsername("priya.teller");
        user.setPasswordHash("hashed_pwd");

        when(userRepository.findByUsername("priya.teller")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong_pwd", "hashed_pwd")).thenReturn(false);

        assertThatThrownBy(() -> authService.login("priya.teller", "wrong_pwd", "123456"))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("Invalid credentials");
    }

    @Test
    @DisplayName("Should detect refresh token reuse and revoke token family")
    void testRefreshTokenReuseDetection() {
        RefreshToken token = new RefreshToken();
        token.setFamilyId("family_123");
        token.setRevoked(true); // Already revoked!

        when(refreshTokenRepository.findByTokenHash("stolen_hash")).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> authService.rotateRefreshToken("stolen_hash"))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("Reuse of revoked refresh token detected");

        verify(refreshTokenRepository).revokeFamily("family_123");
    }
}
