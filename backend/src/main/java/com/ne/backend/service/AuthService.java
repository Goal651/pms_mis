package com.ne.backend.service;

import com.ne.backend.config.JwtUtil;
import com.ne.backend.dto.*;
import com.ne.backend.entity.Otp;
import com.ne.backend.entity.User;
import com.ne.backend.enums.UserStatus;
import com.ne.backend.exception.AppException;
import com.ne.backend.repository.OtpRepository;
import com.ne.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final OtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;
    private final OtpService otpService;

    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new AppException("Email already registered: " + request.getEmail());
        }

        User user = User.builder()
                .fullNames(request.getFullNames())
                .email(request.getEmail())
                .countryCode(request.getCountryCode())
                .phoneNumber(request.getPhoneNumber())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .status(UserStatus.ACTIVE)
                .build();

        userRepository.save(user);
        log.info("User registered: {}", request.getEmail());
    }

    @Transactional
    public void initiateLogin(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new AppException("User not found"));

        if (user.getStatus() == UserStatus.DISABLED) {
            throw new AppException("Account is inactive. Please contact the administrator.");
        }

        String code = otpService.generateAndSaveOtp(user);
        System.out.println("OTP code: " + code);
        emailService.sendOtp(user.getEmail(), user.getFullNames(), code);
    }

    @Transactional
    public LoginResponse verifyOtpAndLogin(String email, String code) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AppException("User not found"));

        otpService.validateOtp(user, code);

        String token = jwtUtil.generateToken(user);

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .fullNames(user.getFullNames())
                .email(user.getEmail())
                .role(user.getRole())
                .build();
    }
}
