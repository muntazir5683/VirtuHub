package com.virtuhub.dto.response;

/** Verified state only — never includes OTP or reset secrets. */
public record VerifyOtpResponse(
        String message,
        boolean verified
) {
}
