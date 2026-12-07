package com.virtuhub.service;

import com.virtuhub.dto.request.ForgotPasswordRequest;
import com.virtuhub.dto.request.ResetPasswordRequest;
import com.virtuhub.dto.request.VerifyResetOtpRequest;
import com.virtuhub.dto.response.MessageResponse;
import com.virtuhub.dto.response.VerifyOtpResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.PasswordResetToken;
import com.virtuhub.model.entity.User;
import com.virtuhub.repository.PasswordResetTokenRepository;
import com.virtuhub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final int MAX_ATTEMPTS = 5;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final MailService mailService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${virtuhub.password-reset.expiry-minutes:10}")
    private int expiryMinutes;

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.notFound("No account is registered with this email address"));

        if (!mailService.isConfigured()) {
            log.error("Password reset blocked: {}", mailService.describeMissingConfig());
            throw ApiException.serviceUnavailable(mailService.describeMissingConfig());
        }

        tokenRepository.invalidateActiveByUserId(user.getId());

        String otp = generateOtp();
        PasswordResetToken record = PasswordResetToken.builder()
                .user(user)
                .otpHash(hashOtp(email, otp))
                .expiresAt(Instant.now().plusSeconds(expiryMinutes * 60L))
                .attemptCount(0)
                .used(false)
                .verified(false)
                .build();
        tokenRepository.save(record);

        try {
            mailService.sendPlainText(
                    email,
                    "VirtuHub password reset code",
                    """
                    Your VirtuHub password reset code is: %s

                    This code expires in %d minutes.
                    If you did not request a reset, you can ignore this email.
                    """.formatted(otp, expiryMinutes)
            );
        } catch (Exception ex) {
            record.setUsed(true);
            log.error("Failed to send password reset OTP email to {}: {}", email, ex.getMessage(), ex);
            throw ApiException.serviceUnavailable(
                    "Could not send OTP email. " + ex.getMessage()
            );
        }

        return new MessageResponse("A 6-digit OTP has been sent to your email.");
    }

    @Transactional
    public VerifyOtpResponse verifyResetOtp(VerifyResetOtpRequest request) {
        String email = normalizeEmail(request.email());
        String otp = request.otp().trim();

        PasswordResetToken record = requireActiveRecord(email);
        if (!otpMatches(record, email, otp)) {
            registerFailedAttempt(record);
            throw ApiException.badRequest("Invalid or expired OTP");
        }

        record.setVerified(true);
        return new VerifyOtpResponse("OTP verified. You can set a new password.", true);
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        String email = normalizeEmail(request.email());
        String otp = request.otp().trim();

        PasswordResetToken record = requireActiveRecord(email);
        if (!otpMatches(record, email, otp)) {
            registerFailedAttempt(record);
            throw ApiException.badRequest("Invalid or expired OTP");
        }

        User user = record.getUser();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        record.setUsed(true);
        record.setVerified(true);
        tokenRepository.invalidateActiveByUserId(user.getId());

        log.info("Password reset via OTP completed for user id={}", user.getId());
        return new MessageResponse("Password updated. You can sign in with your new password.");
    }

    private PasswordResetToken requireActiveRecord(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired OTP"));

        PasswordResetToken record = tokenRepository.findFirstByUserIdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> ApiException.badRequest("Invalid or expired OTP"));

        if (record.isExpired() || record.getAttemptCount() >= MAX_ATTEMPTS) {
            record.setUsed(true);
            throw ApiException.badRequest("Invalid or expired OTP");
        }
        return record;
    }

    private void registerFailedAttempt(PasswordResetToken record) {
        record.setAttemptCount(record.getAttemptCount() + 1);
        if (record.getAttemptCount() >= MAX_ATTEMPTS) {
            record.setUsed(true);
            log.warn("Password reset OTP locked after {} failed attempts for user id={}",
                    MAX_ATTEMPTS, record.getUser().getId());
        }
    }

    private boolean otpMatches(PasswordResetToken record, String email, String otp) {
        return record.getOtpHash().equals(hashOtp(email, otp));
    }

    private String generateOtp() {
        int value = secureRandom.nextInt(1_000_000);
        return String.format("%06d", value);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private static String hashOtp(String email, String otp) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest((email + ":" + otp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
