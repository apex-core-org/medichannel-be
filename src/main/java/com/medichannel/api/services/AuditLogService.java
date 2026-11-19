package com.medichannel.api.services;

import com.medichannel.api.entities.AuditLog;
import com.medichannel.api.entities.User;
import com.medichannel.api.repositories.AuditLogRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Transactional
    public void record(
            UserPrincipal principal,
            String action,
            String entityType,
            Long entityId,
            String ipAddress,
            Map<String, Object> details
    ) {
        User user = principal == null
                ? null
                : userRepository.findById(principal.getId()).orElse(null);

        Map<String, Object> safeDetails = details == null
                ? Map.of()
                : new LinkedHashMap<>(details);

        auditLogRepository.save(AuditLog.builder()
                .user(user)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .ipAddress(blankToNull(ipAddress))
                .details(safeDetails)
                .build());
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
