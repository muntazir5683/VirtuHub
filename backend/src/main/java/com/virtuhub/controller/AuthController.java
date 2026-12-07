package com.virtuhub.controller;

import com.virtuhub.dto.request.ForgotPasswordRequest;
import com.virtuhub.dto.request.LoginRequest;
import com.virtuhub.dto.request.RegisterPmRequest;
import com.virtuhub.dto.request.ResetPasswordRequest;
import com.virtuhub.dto.request.VerifyResetOtpRequest;
import com.virtuhub.dto.response.AuthResponse;
import com.virtuhub.dto.response.MessageResponse;
import com.virtuhub.dto.response.VerifyOtpResponse;
import com.virtuhub.service.AuthService;
import com.virtuhub.service.PasswordResetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    /**
     * Only Project Managers may register.
     * There is no developer registration endpoint.
     */
    @PostMapping("/register-pm")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerPm(@Valid @RequestBody RegisterPmRequest request) {
        return authService.registerPm(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/forgot-password")
    public MessageResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return passwordResetService.forgotPassword(request);
    }

    @PostMapping("/verify-reset-otp")
    public VerifyOtpResponse verifyResetOtp(@Valid @RequestBody VerifyResetOtpRequest request) {
        return passwordResetService.verifyResetOtp(request);
    }

    @PostMapping("/reset-password")
    public MessageResponse resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return passwordResetService.resetPassword(request);
    }
}
