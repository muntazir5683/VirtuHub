package com.virtuhub.dto.response;

import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.Role;

public record AuthResponse(
        String token,
        Long id,
        String email,
        String fullName,
        Role role,
        AvailabilityStatus availabilityStatus
) {
}
