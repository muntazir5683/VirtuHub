package com.virtuhub.service;

import com.virtuhub.dto.request.CreateDeveloperRequest;
import com.virtuhub.dto.response.UserResponse;
import com.virtuhub.exception.ApiException;
import com.virtuhub.model.entity.User;
import com.virtuhub.model.enums.AvailabilityStatus;
import com.virtuhub.model.enums.Role;
import com.virtuhub.repository.UserRepository;
import com.virtuhub.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;
    private final MailService mailService;
    private final LeaveService leaveService;

    @Value("${virtuhub.frontend-base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    /**
     * Only the Project Manager can create developer accounts.
     * Developers cannot self-register.
     * Credentials email is best-effort: account creation always succeeds if save succeeds.
     */
    @Transactional
    public UserResponse createDeveloper(CreateDeveloperRequest request) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();

        String email = request.email().trim().toLowerCase();
        String plainPassword = request.password();

        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Email already registered");
        }

        User developer = User.builder()
                .email(email)
                .password(passwordEncoder.encode(plainPassword))
                .fullName(request.fullName().trim())
                .role(Role.DEVELOPER)
                .availabilityStatus(AvailabilityStatus.ACTIVE)
                .specialization(normalizeSpecialization(request.specialization()))
                .createdBy(pm)
                .build();

        User saved = userRepository.save(developer);
        return sendCredentialsEmail(saved, plainPassword, pm.getFullName());
    }

    private UserResponse sendCredentialsEmail(User developer, String plainPassword, String pmName) {
        String loginUrl = frontendBaseUrl.replaceAll("/$", "") + "/login";
        String specializationLine = developer.getSpecialization() != null
                ? "Specialization / role: " + developer.getSpecialization() + "\n"
                : "";

        if (!mailService.isConfigured()) {
            String notice = "Developer account created, but the credentials email could not be sent: SMTP is not configured.";
            log.error("Credentials email skipped for developer id={} email={}: {}",
                    developer.getId(), developer.getEmail(), mailService.describeMissingConfig());
            return UserResponse.from(developer, false, notice);
        }

        try {
            mailService.sendPlainText(
                    developer.getEmail(),
                    "Your VirtuHub developer account",
                    """
                    Hello %s,

                    %s created a VirtuHub developer account for you.

                    Login email: %s
                    Temporary password: %s
                    %sSign in: %s

                    Please sign in and change your password if needed (Forgot password on the login page).
                    """.formatted(
                            developer.getFullName(),
                            pmName,
                            developer.getEmail(),
                            plainPassword,
                            specializationLine,
                            loginUrl
                    )
            );
            String notice = "Developer account created. Login credentials were emailed to " + developer.getEmail() + ".";
            return UserResponse.from(developer, true, notice);
        } catch (Exception ex) {
            String notice = "Developer account created, but the credentials email could not be sent: " + ex.getMessage();
            log.error("Credentials email failed for developer id={} email={}: {}",
                    developer.getId(), developer.getEmail(), ex.getMessage(), ex);
            return UserResponse.from(developer, false, notice);
        }
    }

    @Transactional
    public List<UserResponse> listMyDevelopers() {
        securityUtils.requireRole(Role.PM);
        return userRepository.findByCreatedById(securityUtils.currentPrincipal().getId()).stream()
                .peek(leaveService::syncDeveloperLeaveStatus)
                .map(UserResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found"));
        ensureCanView(user);
        return UserResponse.from(user);
    }

    /** PM manages a developer's Active / Inactive / On Leave status. */
    @Transactional
    public UserResponse updateDeveloperStatus(Long developerId, AvailabilityStatus status) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        User developer = requireManagedDeveloper(developerId, pm);
        developer.setAvailabilityStatus(status);
        return UserResponse.from(developer);
    }

    /** PM updates developer profile, specialization, and/or status. */
    @Transactional
    public UserResponse updateDeveloper(Long id, String fullName, AvailabilityStatus status, String specialization) {
        securityUtils.requireRole(Role.PM);
        User pm = securityUtils.currentUser();
        User developer = requireManagedDeveloper(id, pm);

        if (fullName != null && !fullName.isBlank()) {
            developer.setFullName(fullName.trim());
        }
        if (status != null) {
            developer.setAvailabilityStatus(status);
        }
        if (specialization != null) {
            developer.setSpecialization(normalizeSpecialization(specialization));
        }
        return UserResponse.from(developer);
    }

    private static String normalizeSpecialization(String specialization) {
        if (specialization == null || specialization.isBlank()) {
            return null;
        }
        String trimmed = specialization.trim();
        return trimmed.length() > 80 ? trimmed.substring(0, 80) : trimmed;
    }

    @Transactional
    public UserResponse me() {
        User user = securityUtils.currentUser();
        leaveService.syncDeveloperLeaveStatus(user);
        return UserResponse.from(user);
    }

    /** Current user (PM or developer) updates own availability — used by PM for On Leave. */
    @Transactional
    public UserResponse updateMyAvailability(AvailabilityStatus status) {
        User user = securityUtils.currentUser();
        user.setAvailabilityStatus(status);
        return UserResponse.from(user);
    }

    private User requireManagedDeveloper(Long developerId, User pm) {
        User developer = userRepository.findById(developerId)
                .orElseThrow(() -> ApiException.notFound("Developer not found"));
        if (developer.getRole() != Role.DEVELOPER
                || developer.getCreatedBy() == null
                || !developer.getCreatedBy().getId().equals(pm.getId())) {
            throw ApiException.forbidden("You can only manage developers you created");
        }
        return developer;
    }

    private void ensureCanView(User user) {
        User actor = securityUtils.currentUser();
        if (actor.getId().equals(user.getId())) {
            return;
        }
        if (actor.getRole() == Role.PM
                && user.getCreatedBy() != null
                && user.getCreatedBy().getId().equals(actor.getId())) {
            return;
        }
        throw ApiException.forbidden("Access denied");
    }
}
