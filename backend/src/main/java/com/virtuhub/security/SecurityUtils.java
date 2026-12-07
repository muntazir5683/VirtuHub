package com.virtuhub.security;

import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SecurityUtils {

    private final UserRepository userRepository;

    public UserPrincipal currentPrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw ApiException.forbidden("Not authenticated");
        }
        return principal;
    }

    public User currentUser() {
        return userRepository.findById(currentPrincipal().getId())
                .orElseThrow(() -> ApiException.notFound("User not found"));
    }

    public void requireRole(Role role) {
        if (currentPrincipal().getRole() != role) {
            throw ApiException.forbidden("Requires role: " + role);
        }
    }

    public boolean isPm() {
        return currentPrincipal().getRole() == Role.PM;
    }
}
