package com.virtuhub.service;

import com.virtuhub.dto.request.LoginRequest;
import com.virtuhub.dto.request.RegisterPmRequest;
import com.virtuhub.dto.response.AuthResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final LeaveService leaveService;

    /**
     * Bootstrap endpoint: only Project Managers may self-register.
     * Developers cannot sign up — they are created by a PM.
     */
    @Transactional
    public AuthResponse registerPm(RegisterPmRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw ApiException.conflict("Email already registered");
        }
        User pm = User.builder()
                .email(request.email().trim().toLowerCase())
                .password(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .role(Role.PM)
                .availabilityStatus(AvailabilityStatus.ACTIVE)
                .build();
        userRepository.save(pm);
        return toAuthResponse(pm);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        User user = userRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> ApiException.notFound("User not found"));
        leaveService.syncDeveloperLeaveStatus(user);
        return toAuthResponse(user);
    }

    private AuthResponse toAuthResponse(User user) {
        return new AuthResponse(
                jwtService.generateToken(user),
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getAvailabilityStatus()
        );
    }
}
