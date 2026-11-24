package com.medichannel.api.services;

import com.medichannel.api.dto.request.CreateStaffRequest;
import com.medichannel.api.dto.request.access.UpdateRolePermissionsRequest;
import com.medichannel.api.dto.request.access.UpdateUserAccessRequest;
import com.medichannel.api.dto.request.access.UpdateUserActiveRequest;
import com.medichannel.api.dto.response.CreateStaffResponse;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.access.AccessUserResponse;
import com.medichannel.api.dto.response.access.PermissionCatalogItemResponse;
import com.medichannel.api.dto.response.access.PermissionMatrixResponse;
import com.medichannel.api.dto.response.access.RoleSummaryResponse;
import com.medichannel.api.dto.response.access.UserAccessResponse;
import com.medichannel.api.entities.Permission;
import com.medichannel.api.entities.Role;
import com.medichannel.api.entities.User;
import com.medichannel.api.entities.UserPermission;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.PermissionRepository;
import com.medichannel.api.repositories.RoleRepository;
import com.medichannel.api.repositories.UserPermissionRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import com.medichannel.api.security.crypto.HmacService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccessControlService {

    private static final Set<String> MEDICAL_MODULES = Set.of("APPOINTMENT", "CONSULTATION", "QUEUE");
    private static final Set<String> STAFF_MODULES = Set.of(
            "USER", "ROLE", "ACCESS", "SPECIALISATION", "ROOM", "DOCTOR_PROFILE",
            "SESSION", "RECEPTION", "CONTENT", "REPORT", "AUDIT"
    );
    private static final Set<String> MANAGER_VISIBLE_ROLES = Set.of("DOCTOR", "MANAGER");
    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789@#$%";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionRepository userPermissionRepository;
    private final AuthService authService;
    private final AuditLogService auditLogService;
    private final AesGcmService aesGcmService;
    private final HmacService hmacService;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional(readOnly = true)
    public PageResponse<AccessUserResponse> listUsers(
            UserPrincipal principal,
            String role,
            Boolean active,
            String email,
            Integer limit,
            Integer offset
    ) {
        int pageSize = limit == null || limit < 1 ? 20 : Math.min(limit, 100);
        int pageOffset = offset == null || offset < 0 ? 0 : offset;

        List<String> roleFilter = resolveRoleFilter(principal, role);
        boolean roleNamesEmpty = roleFilter.isEmpty();
        // Hibernate rejects empty IN lists; pass a placeholder when unrestricted.
        List<String> roleNamesParam = roleNamesEmpty ? List.of("__NONE__") : roleFilter;
        String emailHash = email == null || email.isBlank() ? null : hmacService.hashEmail(email.trim());

        List<User> all = userRepository.findForAccessList(
                roleNamesParam,
                roleNamesEmpty,
                active,
                emailHash
        );

        List<AccessUserResponse> mapped = all.stream()
                .map(this::toAccessUser)
                .sorted(Comparator.comparing(AccessUserResponse::getId))
                .toList();

        long total = mapped.size();
        List<AccessUserResponse> page = mapped.stream()
                .skip(pageOffset)
                .limit(pageSize)
                .toList();

        return PageResponse.<AccessUserResponse>builder()
                .items(page)
                .limit(pageSize)
                .offset(pageOffset)
                .total(total)
                .build();
    }

    @Transactional(readOnly = true)
    public AccessUserResponse getUser(UserPrincipal principal, Long userId) {
        User user = loadUserInScope(principal, userId);
        return toAccessUser(user);
    }

    @Transactional
    public CreateStaffResponse createStaff(CreateStaffRequest request) {
        return authService.createStaff(request);
    }

    @Transactional
    public AccessUserResponse updateActive(
            UserPrincipal principal,
            Long userId,
            UpdateUserActiveRequest request,
            String ipAddress
    ) {
        if (principal.getId().equals(userId)) {
            throw new BadRequestException("Cannot change your own active status");
        }
        User user = loadUserInScope(principal, userId);
        user.setActive(Boolean.TRUE.equals(request.getActive()));
        userRepository.save(user);
        auditLogService.record(
                principal,
                user.isActive() ? "USER_ACTIVATED" : "USER_DEACTIVATED",
                "USER",
                user.getId(),
                ipAddress,
                Map.of("active", user.isActive())
        );
        return toAccessUser(user);
    }

    @Transactional
    public Map<String, String> resetPassword(UserPrincipal principal, Long userId, String ipAddress) {
        if (principal.getId().equals(userId)) {
            throw new BadRequestException("Cannot reset your own password here");
        }
        User user = loadUserInScope(principal, userId);
        String roleName = primaryRoleName(user);
        if ("CUSTOMER".equals(roleName) || "ADMIN".equals(roleName)) {
            throw new BadRequestException("Password reset is only allowed for DOCTOR or MANAGER accounts");
        }
        String temporaryPassword = generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        user.setFailedLoginCount((short) 0);
        user.setLockedUntil(null);
        userRepository.save(user);
        auditLogService.record(
                principal,
                "PASSWORD_RESET",
                "USER",
                user.getId(),
                ipAddress,
                Map.of("role", roleName)
        );
        return Map.of("temporaryPassword", temporaryPassword);
    }

    @Transactional(readOnly = true)
    public List<PermissionCatalogItemResponse> listPermissionCatalog() {
        return permissionRepository.findAllByOrderByModuleAscActionAsc().stream()
                .map(permission -> PermissionCatalogItemResponse.builder()
                        .id(permission.getId())
                        .code(permission.getCode())
                        .module(permission.getModule())
                        .action(permission.getAction())
                        .description(permission.getDescription())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleSummaryResponse> listRoles() {
        return roleRepository.findAllWithPermissions().stream()
                .sorted(Comparator.comparing(Role::getName))
                .map(role -> RoleSummaryResponse.builder()
                        .id(role.getId())
                        .name(role.getName())
                        .description(role.getDescription())
                        .system(role.isSystem())
                        .userCount(roleRepository.countUsersByRoleId(role.getId()))
                        .permissionCount(role.getPermissions() == null ? 0 : role.getPermissions().size())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public PermissionMatrixResponse getRolePermissions(Long roleId) {
        Role role = roleRepository.findByIdWithPermissions(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
        return buildMatrix(role);
    }

    @Transactional
    public PermissionMatrixResponse updateRolePermissions(
            UserPrincipal principal,
            Long roleId,
            UpdateRolePermissionsRequest request,
            String ipAddress
    ) {
        Role role = roleRepository.findByIdWithPermissions(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));

        Set<String> requested = normalizeCodes(request.getPermissionCodes());
        validateRolePermissionGrants(role.getName(), requested);

        List<Permission> permissions = permissionRepository.findByCodeIn(requested);
        if (permissions.size() != requested.size()) {
            Set<String> found = permissions.stream().map(Permission::getCode).collect(Collectors.toSet());
            Set<String> missing = new HashSet<>(requested);
            missing.removeAll(found);
            throw new BadRequestException("Unknown permission codes: " + missing);
        }

        role.setPermissions(new HashSet<>(permissions));
        roleRepository.save(role);

        auditLogService.record(
                principal,
                "ROLE_PERMISSIONS_UPDATED",
                "ROLE",
                role.getId(),
                ipAddress,
                Map.of("role", role.getName(), "permissionCount", permissions.size())
        );

        return buildMatrix(roleRepository.findByIdWithPermissions(roleId).orElse(role));
    }

    @Transactional(readOnly = true)
    public UserAccessResponse getUserAccess(UserPrincipal principal, Long userId) {
        User user = loadUserInScope(principal, userId);
        return toUserAccess(user);
    }

    @Transactional
    public UserAccessResponse updateUserAccess(
            UserPrincipal principal,
            Long userId,
            UpdateUserAccessRequest request,
            String ipAddress
    ) {
        if (principal.getId().equals(userId)) {
            throw new BadRequestException("Cannot change your own access grants");
        }

        User user = loadUserInScope(principal, userId);
        String currentRole = primaryRoleName(user);
        if ("ADMIN".equals(currentRole)) {
            throw new BadRequestException("Cannot change access for ADMIN accounts");
        }

        String newRoleName = request.getRole().trim().toUpperCase();
        Role newRole = roleRepository.findByNameWithPermissions(newRoleName)
                .orElseThrow(() -> new BadRequestException("Unknown role: " + newRoleName));

        Set<String> extraCodes = normalizeCodes(request.getExtraPermissionCodes());
        validateExtraGrants(newRoleName, extraCodes);

        List<Permission> extraPermissions = permissionRepository.findByCodeIn(extraCodes);
        if (extraPermissions.size() != extraCodes.size()) {
            throw new BadRequestException("Unknown permission codes in extra grants");
        }

        user.setRoles(Set.of(newRole));
        userRepository.save(user);

        userPermissionRepository.deleteByUserId(user.getId());
        for (Permission permission : extraPermissions) {
            userPermissionRepository.save(UserPermission.builder()
                    .userId(user.getId())
                    .permissionId(permission.getId())
                    .user(user)
                    .permission(permission)
                    .grantedBy(principal.getId())
                    .grantedAt(OffsetDateTime.now())
                    .build());
        }

        auditLogService.record(
                principal,
                "USER_ACCESS_UPDATED",
                "USER",
                user.getId(),
                ipAddress,
                Map.of("role", newRoleName, "extraCount", extraCodes.size())
        );

        return toUserAccess(userRepository.findByIdWithRolesAndPermissions(userId).orElse(user));
    }

    private List<String> resolveRoleFilter(UserPrincipal principal, String role) {
        if ("MANAGER".equals(principal.getRole())) {
            if (role != null && !role.isBlank()) {
                String requested = role.trim().toUpperCase();
                if (!MANAGER_VISIBLE_ROLES.contains(requested)) {
                    throw new AccessDeniedException("Managers may only view DOCTOR or MANAGER users");
                }
                return List.of(requested);
            }
            return List.of("DOCTOR", "MANAGER");
        }

        if (role != null && !role.isBlank()) {
            return List.of(role.trim().toUpperCase());
        }
        return List.of();
    }

    private User loadUserInScope(UserPrincipal principal, Long userId) {
        User user = userRepository.findByIdWithRolesAndPermissions(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if ("MANAGER".equals(principal.getRole())) {
            String roleName = primaryRoleName(user);
            if (!MANAGER_VISIBLE_ROLES.contains(roleName)) {
                throw new ResourceNotFoundException("User not found");
            }
        }
        return user;
    }

    private AccessUserResponse toAccessUser(User user) {
        OffsetDateTime now = OffsetDateTime.now();
        boolean locked = user.getLockedUntil() != null && user.getLockedUntil().isAfter(now);
        return AccessUserResponse.builder()
                .id(user.getId())
                .fullName(aesGcmService.decrypt(user.getFullNameEnc()))
                .email(aesGcmService.decrypt(user.getEmailEnc()))
                .role(primaryRoleName(user))
                .active(user.isActive())
                .locked(locked)
                .lastLoginAt(user.getLastLoginAt())
                .mustChangePassword(user.isMustChangePassword())
                .build();
    }

    private UserAccessResponse toUserAccess(User user) {
        Role role = user.getRoles().stream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User has no role"));
        List<String> rolePerms = role.getPermissions().stream()
                .map(Permission::getCode)
                .sorted()
                .toList();
        List<String> extra = userPermissionRepository.findByUserIdWithPermission(user.getId()).stream()
                .map(up -> up.getPermission().getCode())
                .sorted()
                .toList();
        Set<String> effective = new LinkedHashSet<>(rolePerms);
        effective.addAll(extra);
        return UserAccessResponse.builder()
                .userId(user.getId())
                .fullName(aesGcmService.decrypt(user.getFullNameEnc()))
                .email(aesGcmService.decrypt(user.getEmailEnc()))
                .role(role.getName())
                .rolePermissions(rolePerms)
                .extraPermissions(extra)
                .effectivePermissions(effective.stream().sorted().toList())
                .build();
    }

    private PermissionMatrixResponse buildMatrix(Role role) {
        List<Permission> catalog = permissionRepository.findAllByOrderByModuleAscActionAsc();
        Set<String> granted = role.getPermissions() == null
                ? Set.of()
                : role.getPermissions().stream().map(Permission::getCode).collect(Collectors.toSet());

        Map<String, MutableModuleRow> rows = new LinkedHashMap<>();
        for (Permission permission : catalog) {
            MutableModuleRow row = rows.computeIfAbsent(permission.getModule(), MutableModuleRow::new);
            String action = permission.getAction() == null ? "" : permission.getAction().toUpperCase();
            boolean on = granted.contains(permission.getCode());
            switch (action) {
                case "READ" -> {
                    row.readAvailable = true;
                    row.read = on;
                }
                case "WRITE" -> {
                    row.writeAvailable = true;
                    row.write = on;
                }
                case "UPDATE" -> {
                    row.updateAvailable = true;
                    row.update = on;
                }
                default -> {
                }
            }
        }

        List<PermissionMatrixResponse.ModuleMatrixRow> modules = rows.values().stream()
                .map(MutableModuleRow::toResponse)
                .toList();

        return PermissionMatrixResponse.builder()
                .roleId(role.getId())
                .roleName(role.getName())
                .modules(modules)
                .build();
    }

    private static final class MutableModuleRow {
        private final String module;
        private boolean read;
        private boolean write;
        private boolean update;
        private boolean readAvailable;
        private boolean writeAvailable;
        private boolean updateAvailable;

        private MutableModuleRow(String module) {
            this.module = module;
        }

        private PermissionMatrixResponse.ModuleMatrixRow toResponse() {
            return PermissionMatrixResponse.ModuleMatrixRow.builder()
                    .module(module)
                    .read(read)
                    .write(write)
                    .update(update)
                    .readAvailable(readAvailable)
                    .writeAvailable(writeAvailable)
                    .updateAvailable(updateAvailable)
                    .build();
        }
    }

    private void validateRolePermissionGrants(String roleName, Set<String> codes) {
        List<Permission> permissions = permissionRepository.findByCodeIn(codes);
        Map<String, Permission> byCode = permissions.stream()
                .collect(Collectors.toMap(Permission::getCode, p -> p));

        for (String code : codes) {
            Permission permission = byCode.get(code);
            if (permission == null) {
                continue;
            }
            String module = permission.getModule();
            if (("MANAGER".equals(roleName) || "ADMIN".equals(roleName))
                    && MEDICAL_MODULES.contains(module)
                    && !"QUEUE".equals(module)) {
                // Managers may keep QUEUE_READ for live boards; never CONSULTATION / APPOINTMENT
                if ("CONSULTATION".equals(module) || "APPOINTMENT".equals(module)) {
                    throw new BadRequestException("Cannot grant medical module " + module + " to " + roleName);
                }
            }
            if ("ADMIN".equals(roleName) && MEDICAL_MODULES.contains(module)) {
                throw new BadRequestException("Cannot grant medical module " + module + " to ADMIN");
            }
            if ("MANAGER".equals(roleName) && ("CONSULTATION".equals(module) || "APPOINTMENT".equals(module))) {
                throw new BadRequestException("Cannot grant medical module " + module + " to MANAGER");
            }
            if ("CUSTOMER".equals(roleName) && STAFF_MODULES.contains(module)) {
                throw new BadRequestException("Cannot grant staff module " + module + " to CUSTOMER");
            }
            if ("CUSTOMER".equals(roleName) && "QUEUE".equals(module)
                    && !"QUEUE_READ".equals(code)) {
                throw new BadRequestException("CUSTOMER may only have QUEUE_READ from the queue module");
            }
        }

        if ("MANAGER".equals(roleName)) {
            for (String code : codes) {
                if (code.startsWith("QUEUE_") && !"QUEUE_READ".equals(code)) {
                    throw new BadRequestException("MANAGER may only have QUEUE_READ");
                }
                if (code.startsWith("USER_") && !"USER_READ".equals(code)) {
                    throw new BadRequestException("MANAGER may only have USER_READ");
                }
                if (code.startsWith("ROLE_") && !"ROLE_READ".equals(code)) {
                    throw new BadRequestException("MANAGER may only have ROLE_READ");
                }
                if (code.startsWith("ACCESS_") && !"ACCESS_READ".equals(code)) {
                    throw new BadRequestException("MANAGER may only have ACCESS_READ");
                }
            }
        }
    }

    private void validateExtraGrants(String roleName, Set<String> codes) {
        validateRolePermissionGrants(roleName, codes);
        if ("ADMIN".equals(roleName)) {
            throw new BadRequestException("Cannot assign ADMIN role via user access");
        }
    }

    private Set<String> normalizeCodes(List<String> codes) {
        if (codes == null) {
            return Set.of();
        }
        return codes.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(c -> c.trim().toUpperCase())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private String primaryRoleName(User user) {
        return user.getRoles().stream()
                .findFirst()
                .map(Role::getName)
                .orElse("UNKNOWN");
    }

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            int idx = secureRandom.nextInt(TEMP_PASSWORD_CHARS.length());
            sb.append(TEMP_PASSWORD_CHARS.charAt(idx));
        }
        sb.setCharAt(0, 'A');
        sb.setCharAt(1, 'a');
        sb.setCharAt(2, '1');
        return sb.toString();
    }
}
