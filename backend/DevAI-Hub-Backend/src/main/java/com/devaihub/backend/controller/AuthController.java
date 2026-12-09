package com.devaihub.backend.controller;

import com.devaihub.backend.dto.AuthResponse;
import com.devaihub.backend.dto.LoginRequest;
import com.devaihub.backend.dto.RegisterRequest;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.devaihub.backend.dto.ForgotPasswordRequest;
import com.devaihub.backend.services.PasswordResetService;
import com.devaihub.backend.dto.ResetPasswordRequest;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final PasswordResetService passwordResetService;

    public AuthController(
            AuthService authService,
            UserRepository userRepository,
            PasswordResetService passwordResetService
    ) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(
            @Valid @RequestBody RegisterRequest request
    ) {

        return ResponseEntity.ok(
                authService.register(request)
        );
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {

        String token = authService.login(request);

        return ResponseEntity.ok(
                new AuthResponse(
                        token,
                        "Login successful"
                )
        );
    }

    @GetMapping("/me")
    public ResponseEntity<Long> getCurrentUserId(
            Authentication authentication
    ) {

        User user = userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );

        return ResponseEntity.ok(
                user.getId()
        );
    }
    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request
    ) {
        passwordResetService.createResetToken(request.getEmail());

        return ResponseEntity.ok(
                "Password reset request created successfully"
        );
    }
    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        passwordResetService.resetPassword(request);

        return ResponseEntity.ok(
                "Password reset successfully"
        );
    }
}