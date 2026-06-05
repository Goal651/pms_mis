package com.ne.backend.service;

import com.ne.backend.entity.Otp;
import com.ne.backend.entity.User;
import com.ne.backend.exception.AppException;
import com.ne.backend.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private final OtpRepository otpRepository;

    @Value("${otp.expiration.minutes:5}")
    private int otpExpirationMinutes;

    @Value("${otp.length:6}")
    private int otpLength;

    @Transactional
    public String generateAndSaveOtp(User user) {
        otpRepository.deleteByEmail(user.getEmail());

        String code = generateRandomCode();

        Otp otp = Otp.builder()
                .email(user.getEmail())
                .code(code)
                .expiresAt(LocalDateTime.now().plusMinutes(otpExpirationMinutes))
                .used(false)
                .build();

        otpRepository.save(otp);
        log.info("[DEV] OTP for {}: {}", user.getEmail(), code);
        return code;
    }

    @Transactional
    public void validateOtp(User user, String code) {
        Otp otp = otpRepository.findByEmailAndCodeAndUsedFalse(user.getEmail(), code)
                .orElseThrow(() -> new AppException("Invalid OTP code"));

        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AppException("OTP has expired. Please request a new one.");
        }

        otp.setUsed(true);
        otpRepository.save(otp);
    }

    private String generateRandomCode() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < otpLength; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }
}
