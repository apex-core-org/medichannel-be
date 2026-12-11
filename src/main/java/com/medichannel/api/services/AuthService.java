package com.medichannel.api.services;

import com.medichannel.api.dto.request.ChangePasswordRequest;
import com.medichannel.api.dto.request.CreateStaffRequest;
import com.medichannel.api.dto.request.LoginRequest;
import com.medichannel.api.dto.request.RegisterRequest;
import com.medichannel.api.dto.response.AuthResponse;
import com.medichannel.api.dto.response.CreateStaffResponse;
import com.medichannel.api.dto.response.UserSummaryResponse;
import com.medichannel.api.entities.Admin;
import com.medichannel.api.entities.Manager;
import com.medichannel.api.entities.Patient;
import com.medichannel.api.entities.Permission;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.exceptions.UnauthorizedException;
import com.medichannel.api.repositories.AdminRepository;
import com.medichannel.api.repositories.ManagerRepository;
import com.medichannel.api.repositories.PatientRepository;
import com.medichannel.api.repositories.RoleRepository;
import com.medichannel.api.repositories.UserPermissionRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.JwtService;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String GENERIC_LOGIN_ERROR = "Invalid email/phone or password";
    private static final java.util.regex.Pattern PHONE_LOGIN =
            java.util.regex.Pattern.compile("^07\\d{8}$");
    private static final short MAX_FAILED_LOGINS = 5;
    private static final int LOCK_MINUTES = 15;
    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$%";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PatientRepository patientRepository;
    private final AdminRepository adminRepository;
    private final ManagerRepository managerRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AesGcmService aesGcmService;
    private final HmacService hmacService;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public UserSummaryResponse registerCustomer(RegisterRequest request) {
        String emailHash = hmacService.hashEmail(request.getEmail());
        String nicHash = hmacService.hashNic(request.getNic());

        if (userRepository.existsByEmailHash(emailHash)) {
            throw new ConflictException("An account with this email already exists");
        }
        if (patientRepository.existsByNicHash(nicHash)) {
            throw new ConflictException("An account with this NIC already exists");
        }

        Role customerRole = roleRepository.findByNameWithPermissions("CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role is not seeded"));

        User user = User.builder()
                .emailEnc(aesGcmService.encrypt(request.getEmail().trim().toLowerCase()))
                .emailHash(emailHash)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullNameEnc(aesGcmService.encrypt(request.getFullName().trim()))
                .active(true)
                .mustChangePassword(false)
                .roles(Set.of(customerRole))
                .build();

        userRepository.save(user);

        String phone = request.getPhone().trim();
        Patient patient = Patient.builder()
                .user(user)
                .nicEnc(aesGcmService.encrypt(request.getNic().trim().toUpperCase()))
                .nicHash(nicHash)
                .dobEnc(aesGcmService.encrypt(request.getDob()))
                .gender(request.getGender())
                .phoneEnc(aesGcmService.encrypt(phone))
                .phoneHash(hmacService.hashPhone(phone))
                .addressEnc(aesGcmService.encrypt(request.getAddress().trim()))
                .build();
        patientRepository.save(patient);

        return toUserSummary(user);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse login(LoginRequest request, String ipAddress) {
        String identifier = request.getEmail() == null ? "" : request.getEmail().trim();
        String identifierType = PHONE_LOGIN.matcher(identifier).matches() ? "phone" : "email";

        Optional<User> found = findUserForLogin(identifier);
        if (found.isEmpty()) {
            auditLogService.recordForUser(
                    null,
                    "LOGIN_FAILED",
                    "AUTH",
                    null,
                    ipAddress,
                    Map.of("identifierType", identifierType)
            );
            throw new UnauthorizedException(GENERIC_LOGIN_ERROR);
        }

        User user = found.get();
        if (!user.isActive()) {
            auditLogService.recordForUser(
                    user.getId(),
                    "LOGIN_FAILED",
                    "AUTH",
                    user.getId(),
                    ipAddress,
                    Map.of("identifierType", identifierType, "reason", "inactive")
            );
            throw new UnauthorizedException(GENERIC_LOGIN_ERROR);
        }

        OffsetDateTime now = OffsetDateTime.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            auditLogService.recordForUser(
                    user.getId(),
                    "LOGIN_FAILED",
                    "AUTH",
                    user.getId(),
                    ipAddress,
                    Map.of("identifierType", identifierType, "reason", "locked")
            );
            throw new UnauthorizedException("Account is temporarily locked. Try again later");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            short failures = (short) (user.getFailedLoginCount() + 1);
            user.setFailedLoginCount(failures);
            if (failures >= MAX_FAILED_LOGINS) {
                user.setLockedUntil(now.plusMinutes(LOCK_MINUTES));
                user.setFailedLoginCount((short) 0);
                userRepository.save(user);
                auditLogService.recordForUser(
                        user.getId(),
                        "ACCOUNT_LOCKED",
                        "USER",
                        user.getId(),
                        ipAddress,
                        Map.of("lockMinutes", LOCK_MINUTES)
                );
            } else {
                userRepository.save(user);
            }
            auditLogService.recordForUser(
                    user.getId(),
                    "LOGIN_FAILED",
                    "AUTH",
                    user.getId(),
                    ipAddress,
                    Map.of("identifierType", identifierType)
            );
            throw new UnauthorizedException(GENERIC_LOGIN_ERROR);
        }

        user.setFailedLoginCount((short) 0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepository.save(user);

        AuthResponse response = buildAuthResponse(user);
        auditLogService.recordForUser(
                user.getId(),
                "LOGIN_SUCCESS",
                "AUTH",
                user.getId(),
                ipAddress,
                Map.of("role", response.getRole())
        );
        return response;
    }

    @Transactional
    public AuthResponse changePassword(
            UserPrincipal principal,
            ChangePasswordRequest request,
            String ipAddress
    ) {
        User user = userRepository.findByIdWithRolesAndPermissions(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);

        auditLogService.record(
                principal,
                "PASSWORD_CHANGED",
                "USER",
                user.getId(),
                ipAddress,
                Map.of()
        );

        return buildAuthResponse(user);
    }

    private Optional<User> findUserForLogin(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return Optional.empty();
        }
        String value = identifier.trim();
        if (PHONE_LOGIN.matcher(value).matches()) {
            return patientRepository.findByPhoneHash(hmacService.hashPhone(value))
                    .map(Patient::getUser)
                    .map(User::getId)
                    .flatMap(userRepository::findByIdWithRolesAndPermissions);
        }
        return userRepository.findByEmailHashWithRolesAndPermissions(hmacService.hashEmail(value));
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse me(UserPrincipal principal) {
        User user = userRepository.findByIdWithRolesAndPermissions(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    @Transactional
    public CreateStaffResponse createStaff(CreateStaffRequest request) {
        String roleName = request.getRole().trim().toUpperCase();
        if (!"DOCTOR".equals(roleName) && !"MANAGER".equals(roleName) && !"ADMIN".equals(roleName)) {
            throw new BadRequestException("role must be DOCTOR, MANAGER or ADMIN");
        }

        if (("ADMIN".equals(roleName) || "MANAGER".equals(roleName))
                && (request.getPhone() == null || request.getPhone().isBlank())) {
            throw new BadRequestException("phone is required when creating an " + roleName);
        }

        String emailHash = hmacService.hashEmail(request.getEmail());
        if (userRepository.existsByEmailHash(emailHash)) {
            throw new ConflictException("An account with this email already exists");
        }

        Role role = roleRepository.findByNameWithPermissions(roleName)
                .orElseThrow(() -> new IllegalStateException(roleName + " role is not seeded"));

        String temporaryPassword = generateTemporaryPassword();
        String email = request.getEmail().trim().toLowerCase();
        String fullName = request.getFullName().trim();

        User user = User.builder()
                .emailEnc(aesGcmService.encrypt(email))
                .emailHash(emailHash)
                .passwordHash(passwordEncoder.encode(temporaryPassword))
                .fullNameEnc(aesGcmService.encrypt(fullName))
                .active(true)
                .mustChangePassword(true)
                .roles(Set.of(role))
                .build();
        userRepository.save(user);

        CreateStaffResponse.CreateStaffResponseBuilder response = CreateStaffResponse.builder()
                .userId(user.getId())
                .email(email)
                .fullName(fullName)
                .role(roleName)
                .temporaryPassword(temporaryPassword)
                .mustChangePassword(true);

        if ("ADMIN".equals(roleName) || "MANAGER".equals(roleName)) {
            String phone = request.getPhone().trim();
            String designation = request.getDesignation() == null || request.getDesignation().isBlank()
                    ? null
                    : request.getDesignation().trim();

            if ("ADMIN".equals(roleName)) {
                Admin admin = Admin.builder()
                        .user(user)
                        .phoneEnc(aesGcmService.encrypt(phone))
                        .designation(designation)
                        .build();
                adminRepository.save(admin);
                response.adminId(admin.getId()).phone(phone).designation(designation);
            } else {
                Manager manager = Manager.builder()
                        .user(user)
                        .phoneEnc(aesGcmService.encrypt(phone))
                        .designation(designation)
                        .build();
                managerRepository.save(manager);
                response.managerId(manager.getId()).phone(phone).designation(designation);
            }
        }

        return response.build();
    }

    private AuthResponse buildAuthResponse(User user) {
        Role role = resolvePrimaryRole(user);
        List<String> permissions = resolvePermissionCodes(user, role);
        String token = jwtService.generateToken(
                user.getId(),
                role.getName(),
                permissions,
                user.isMustChangePassword()
        );
        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .role(role.getName())
                .permissions(permissions)
                .mustChangePassword(user.isMustChangePassword())
                .build();
    }

    private UserSummaryResponse toUserSummary(User user) {
        Role role = resolvePrimaryRole(user);
        List<String> permissions = resolvePermissionCodes(user, role);
        return UserSummaryResponse.builder()
                .userId(user.getId())
                .email(aesGcmService.decrypt(user.getEmailEnc()))
                .fullName(aesGcmService.decrypt(user.getFullNameEnc()))
                .role(role.getName())
                .permissions(permissions)
                .mustChangePassword(user.isMustChangePassword())
                .active(user.isActive())
                .build();
    }

    private List<String> resolvePermissionCodes(User user, Role role) {
        Set<String> codes = role.getPermissions().stream()
                .map(Permission::getCode)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        userPermissionRepository.findByUserIdWithPermission(user.getId()).stream()
                .map(up -> up.getPermission().getCode())
                .forEach(codes::add);
        return codes.stream().sorted().toList();
    }

    private Role resolvePrimaryRole(User user) {
        return user.getRoles().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User has no role assigned"));
    }

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            int idx = secureRandom.nextInt(TEMP_PASSWORD_CHARS.length());
            sb.append(TEMP_PASSWORD_CHARS.charAt(idx));
        }
        // Ensure complexity for BR-10 style password rules
        sb.setCharAt(0, 'A');
        sb.setCharAt(1, 'a');
        sb.setCharAt(2, '1');
        return sb.toString();
    }
}
