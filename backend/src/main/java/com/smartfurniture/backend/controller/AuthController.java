package com.smartfurniture.backend.controller;

import com.smartfurniture.backend.dto.auth.AuthResponse;
import com.smartfurniture.backend.dto.auth.ForgotPasswordRequest;
import com.smartfurniture.backend.dto.auth.LoginRequest;
import com.smartfurniture.backend.dto.auth.MessageResponse;
import com.smartfurniture.backend.dto.auth.ResetPasswordRequest;
import com.smartfurniture.backend.service.AuthService;
import com.smartfurniture.backend.dto.auth.Registration;
import com.smartfurniture.backend.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final RegistrationService registration;

    @PostMapping("/api/v1/auth/register/request-otp")
    public MessageResponse requestOtp(@Valid @RequestBody Registration.Identity request) {
        return registration.requestOtp(request);
    }

    @PostMapping("/api/v1/auth/register/verify-otp")
    public Registration.Verified verifyOtp(@Valid @RequestBody Registration.Verification request) {
        return registration.verify(request);
    }

    @PostMapping("/api/v1/auth/register")
    public MessageResponse register(@Valid @RequestBody Registration.Account request) {
        return registration.create(request);
    }

    @PostMapping("/api/v1/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/api/v1/auth/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return authService.requestPasswordReset(request);
    }

    @PostMapping("/api/v1/auth/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }
}
