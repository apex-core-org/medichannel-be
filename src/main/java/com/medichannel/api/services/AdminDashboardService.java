package com.medichannel.api.services;

import com.medichannel.api.dto.response.admin.AdminDashboardResponse;
import com.medichannel.api.repositories.AuditLogRepository;
import com.medichannel.api.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public AdminDashboardResponse getOverview() {
        Map<String, Long> usersByRole = new LinkedHashMap<>();
        usersByRole.put("CUSTOMER", 0L);
        usersByRole.put("DOCTOR", 0L);
        usersByRole.put("MANAGER", 0L);
        usersByRole.put("ADMIN", 0L);

        for (Object[] row : userRepository.countGroupedByRole()) {
            String role = String.valueOf(row[0]);
            long count = ((Number) row[1]).longValue();
            usersByRole.put(role, count);
        }

        LocalDate today = LocalDate.now(COLOMBO);
        OffsetDateTime from = today.atStartOfDay(COLOMBO).toOffsetDateTime();
        OffsetDateTime to = today.plusDays(1).atStartOfDay(COLOMBO).toOffsetDateTime();

        Map<String, Long> auditActionsToday = new LinkedHashMap<>();
        for (Object[] row : auditLogRepository.countGroupedByActionBetween(from, to)) {
            auditActionsToday.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        return new AdminDashboardResponse(
                usersByRole,
                userRepository.count(),
                userRepository.countByActiveTrue(),
                userRepository.countByActiveFalse(),
                userRepository.countCurrentlyLocked(OffsetDateTime.now()),
                userRepository.countByMustChangePasswordTrue(),
                auditLogService.countActionToday("LOGIN_SUCCESS"),
                auditLogService.countActionToday("LOGIN_FAILED"),
                auditLogRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(from, to),
                auditActionsToday
        );
    }
}
