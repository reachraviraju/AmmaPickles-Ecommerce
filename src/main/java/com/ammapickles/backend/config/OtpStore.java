package com.ammapickles.backend.config;

import com.ammapickles.backend.entity.OtpVerification;
import com.ammapickles.backend.repository.OtpVerificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class OtpStore {

    private final OtpVerificationRepository otpRepository;
    private final SecureRandom random = new SecureRandom();
    private static final int OTP_VALID_MINUTES = 10;
    private static final int MAX_VERIFY_ATTEMPTS = 5;
    
    
    
    @Transactional
    public String generateOtp(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        LocalDateTime now = LocalDateTime.now();

        OtpVerification existing = otpRepository.findByEmail(normalizedEmail).orElse(null);

        // 🔴 FIRST TIME USER
        if (existing == null) {
            String otp = String.format("%06d", random.nextInt(1_000_000));

            OtpVerification entry = OtpVerification.builder()
                    .email(normalizedEmail)
                    .otp(otp)
                    .expiresAt(now.plusMinutes(OTP_VALID_MINUTES))
                    .verified(false)
                    .attemptCount(0)
                    .requestCount(1) // 🔥 new field
                    .firstRequestTime(now)
                    .build();

            otpRepository.saveAndFlush(entry);
            return otp;
        }

        // 🔴 RESET WINDOW (after 10 mins)
        if (existing.getFirstRequestTime() == null ||
            existing.getFirstRequestTime().plusMinutes(10).isBefore(now)) {

            existing.setRequestCount(0);
            existing.setFirstRequestTime(now);
        }

        // 🔴 LIMIT: MAX 3 REQUESTS
        if (existing.getRequestCount() >= 3) {
            throw new RuntimeException("Too many OTP requests. Try again after 10 minutes.");
        }

        // 🔴 COOLDOWN: 60 sec
        long secondsSinceLastOtp = java.time.Duration.between(
                existing.getExpiresAt().minusMinutes(OTP_VALID_MINUTES),
                now
        ).getSeconds();

        if (secondsSinceLastOtp < 60) {
            throw new RuntimeException("Please wait 60 seconds before requesting OTP again.");
        }

        // 🔴 GENERATE NEW OTP
        String otp = String.format("%06d", random.nextInt(1_000_000));

        existing.setOtp(otp);
        existing.setExpiresAt(now.plusMinutes(OTP_VALID_MINUTES));
        existing.setVerified(false);
        existing.setAttemptCount(0);

        // 🔥 INCREMENT COUNT
        existing.setRequestCount(existing.getRequestCount() + 1);

        otpRepository.saveAndFlush(existing);

        return otp;
    }

    

    @Transactional
    public String validate(String email, String otp) {
        if (email == null || email.isBlank() || otp == null || otp.isBlank()) {
            return "invalid";
        }

        String normalizedEmail = email.trim().toLowerCase();
        OtpVerification entry = otpRepository.findByEmail(normalizedEmail).orElse(null);

        if (entry == null) return "invalid";

        if (entry.isExpired()) {
            otpRepository.deleteByEmail(normalizedEmail);
            otpRepository.flush();
            return "expired";
        }

        if (entry.getAttemptCount() >= MAX_VERIFY_ATTEMPTS) {
            return "locked";
        }

        if (!entry.getOtp().equals(otp.trim())) {
            int attempts = entry.getAttemptCount() + 1;
            entry.setAttemptCount(attempts);
            otpRepository.saveAndFlush(entry);
            return attempts >= MAX_VERIFY_ATTEMPTS ? "locked" : "invalid";
        }

        entry.setAttemptCount(0);
        entry.setVerified(true);
        otpRepository.saveAndFlush(entry);
        return "ok";
    }

    @Transactional(readOnly = true)
    public boolean isVerified(String email) {
        if (email == null || email.isBlank()) return false;
        return otpRepository.findByEmail(email.trim().toLowerCase())
                .map(e -> e.isVerified() && !e.isExpired())
                .orElse(false);
    }

    @Transactional
    public void clear(String email) {
        if (email == null || email.isBlank()) return;
        otpRepository.deleteByEmail(email.trim().toLowerCase());
        otpRepository.flush();
    }
}