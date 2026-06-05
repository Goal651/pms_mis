package com.ne.backend.controller;

import com.ne.backend.dto.*;
import com.ne.backend.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "User registration and JWT login")
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Register a new user (ADMIN only via Swagger/Postman)")
    @PostMapping("/register")
    public ApiResponse<?> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return ApiResponse.builder().success(true).message("User registered successfully").build();
    }

    @Operation(summary = "Initiate login – validates credentials and sends OTP")
    @PostMapping("/login")
    public ApiResponse<?> login(@Valid @RequestBody LoginRequest request) {
        authService.initiateLogin(request);
        return ApiResponse.builder().success(true).message("OTP sent to your email. Please verify to complete login.").build();
    }

    @Operation(summary = "Verify OTP and receive JWT token")
    @PostMapping("/verify-otp")
    public ApiResponse<LoginResponse> verifyOtp(@Valid @RequestBody OtpVerificationRequest request) {
        return ApiResponse.<LoginResponse>builder()
                .success(true)
                .message("Login successful")
                .data(authService.verifyOtpAndLogin(request.getEmail(), request.getCode()))
                .build();
    }
}
