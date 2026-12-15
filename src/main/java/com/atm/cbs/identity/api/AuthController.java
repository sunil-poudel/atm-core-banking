package com.atm.cbs.identity.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.identity.service.StaffAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final StaffAuthService authService;

    public AuthController(StaffAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<StaffAuthService.LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        var response = authService.login(request.username(), request.password(), request.totpCode());
        return ResponseEntity.ok(ApiResponse.of(response));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<StaffAuthService.RefreshResponse>> refresh(
            @Valid @RequestBody RefreshRequest request) {
        var response = authService.rotateRefreshToken(request.refreshToken());
        return ResponseEntity.ok(ApiResponse.of(response));
    }

    public record LoginRequest(
            @NotBlank(message = "Username is required") String username,
            @NotBlank(message = "Password is required") String password,
            String totpCode) {}

    public record RefreshRequest(@NotBlank(message = "Refresh token is required") String refreshToken) {}
}
