package com.medichannel.api.services;

import com.medichannel.api.common.pagination.Pagination;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.audit.AuditLogResponse;
import com.medichannel.api.entities.AuditLog;
import com.medichannel.api.entities.User;
import com.medichannel.api.repositories.AuditLogRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private static final ZoneId COLOMBO = ZoneId.of("Asia/Colombo");

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final AesGcmService aesGcmService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            UserPrincipal principal,
            String action,
            String entityType,
            Long entityId,
            String ipAddress,
            Map<String, Object> details
    ) {
        Long userId = principal == null ? null : principal.getId();
        recordForUser(userId, action, entityType, entityId, ipAddress, details);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordForUser(
            Long userId,
            String action,
            String entityType,
            Long entityId,
            String ipAddress,
            Map<String, Object> details
    ) {
        User user = userId == null
                ? null
                : userRepository.findById(userId).orElse(null);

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

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> list(
            String action,
            String entityType,
            Long userId,
            LocalDate fromDate,
            LocalDate toDate,
            Integer limit,
            Integer offset
    ) {
        Pagination.Params pageParams = Pagination.resolve(limit, offset);
        // Concrete bounds avoid PostgreSQL "could not determine data type" for null timestamps.
        OffsetDateTime from = fromDate == null
                ? OffsetDateTime.of(1970, 1, 1, 0, 0, 0, 0, java.time.ZoneOffset.UTC)
                : fromDate.atStartOfDay(COLOMBO).toOffsetDateTime();
        OffsetDateTime toExclusive = toDate == null
                ? OffsetDateTime.of(9999, 12, 31, 0, 0, 0, 0, java.time.ZoneOffset.UTC)
                : toDate.plusDays(1).atStartOfDay(COLOMBO).toOffsetDateTime();

        String normalisedAction = blankToNull(action == null ? null : action.trim().toUpperCase());
        String normalisedEntityType = blankToNull(entityType == null ? null : entityType.trim().toUpperCase());

        Page<AuditLog> page = auditLogRepository.search(
                normalisedAction,
                normalisedEntityType,
                userId,
                from,
                toExclusive,
                Pagination.toPageable(pageParams, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return Pagination.fromPage(page, pageParams, this::toResponse);
    }

    public long countActionToday(String action) {
        LocalDate today = LocalDate.now(COLOMBO);
        OffsetDateTime from = today.atStartOfDay(COLOMBO).toOffsetDateTime();
        OffsetDateTime to = today.plusDays(1).atStartOfDay(COLOMBO).toOffsetDateTime();
        return auditLogRepository.countByActionAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                action, from, to
        );
    }

    private AuditLogResponse toResponse(AuditLog log) {
        Long userId = null;
        String userName = null;
        if (log.getUser() != null) {
            userId = log.getUser().getId();
            try {
                userName = aesGcmService.decrypt(log.getUser().getFullNameEnc());
            } catch (RuntimeException ignored) {
                userName = null;
            }
        }
        return new AuditLogResponse(
                log.getId(),
                userId,
                userName,
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getIpAddress(),
                log.getDetails() == null ? Map.of() : log.getDetails(),
                log.getCreatedAt()
        );
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
