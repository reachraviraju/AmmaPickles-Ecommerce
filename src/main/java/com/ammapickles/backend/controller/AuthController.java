package com.ammapickles.backend.controller;

import com.ammapickles.backend.dto.auth.AuthResponse;
import com.ammapickles.backend.dto.auth.ForgotPasswordRequest;
import com.ammapickles.backend.dto.auth.LoginRequest;
import com.ammapickles.backend.dto.auth.RegisterRequest;
import com.ammapickles.backend.dto.auth.ResetPasswordRequest;
import com.ammapickles.backend.dto.common.ApiResponse;
import com.ammapickles.backend.repository.UserRepository;
import com.ammapickles.backend.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        log.warn("Blocked /api/auth/register attempt for email: {}", request.getEmail());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("API registration is disabled. Please register on the web page with email OTP verification."));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request) {
        log.info("Login request for: {}", request.getIdentifier());
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("Login successful", response));
    }

    // Used by register form for live email availability check
    @GetMapping("/check-email")
    public ResponseEntity<ApiResponse<Boolean>> checkEmail(@RequestParam String email) {
        String normalizedEmail = email != null ? email.trim().toLowerCase() : "";
        log.info("Checking email availability: {}", normalizedEmail);
        boolean available = !userRepository.existsByEmail(normalizedEmail);
        String message = available ? "Email is available" : "Email already registered";
        return ResponseEntity.ok(ApiResponse.success(message, available));
    }

    // Used by register form for live phone availability check
    @GetMapping("/check-phone")
    public ResponseEntity<ApiResponse<Boolean>> checkPhone(@RequestParam String phone) {
        String normalized = phone != null ? phone.trim() : "";
        boolean available = normalized.isEmpty() || !userRepository.existsByPhoneNumber(normalized);
        String message = available ? "Phone number is available" : "This number is already used by an account. Leave this blank or log in";
        return ResponseEntity.ok(ApiResponse.success(message, available));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        log.info("Forgot password request for: {}", request.getEmail());
        authService.forgotPassword(request.getEmail());
        return ResponseEntity.ok(ApiResponse.success(
                "If this email is registered, a reset link has been sent."));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPasswordWithToken(
            @RequestParam String token,
            @Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPasswordWithToken(token, request);
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully"));
    }
}