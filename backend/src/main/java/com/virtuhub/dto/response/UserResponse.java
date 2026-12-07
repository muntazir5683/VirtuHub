package com.virtuhub.dto.response;

import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.Role;

import java.time.Instant;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        AvailabilityStatus availabilityStatus,
        String specialization,
        Instant createdAt,
        Boolean credentialsEmailSent,
        String notice
) {
    public static UserResponse from(User user) {
        return from(user, null, null);
    }

    public static UserResponse from(User user, Boolean credentialsEmailSent, String notice) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAvailabilityStatus(),
                user.getSpecialization(),
                user.getCreatedAt(),
                credentialsEmailSent,
                notice
        );
    }
}
