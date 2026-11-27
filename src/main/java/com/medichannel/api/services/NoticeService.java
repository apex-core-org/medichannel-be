package com.medichannel.api.services;

import com.medichannel.api.common.pagination.Pagination;
import com.medichannel.api.dto.request.notice.CreateNoticeRequest;
import com.medichannel.api.dto.request.notice.UpdateNoticeRequest;
import com.medichannel.api.dto.request.notice.UpdateNoticeStatusRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.dto.response.notice.NoticeResponse;
import com.medichannel.api.entities.Notice;
import com.medichannel.api.entities.User;
import com.medichannel.api.exceptions.BadRequestException;
import com.medichannel.api.exceptions.ConflictException;
import com.medichannel.api.exceptions.ResourceNotFoundException;
import com.medichannel.api.repositories.NoticeRepository;
import com.medichannel.api.repositories.UserRepository;
import com.medichannel.api.security.UserPrincipal;
import com.medichannel.api.security.crypto.AesGcmService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class NoticeService {

    private static final Set<String> NOTICE_STATUSES =
            Set.of("PUBLISHED", "HIDDEN", "REMOVED");

    private final NoticeRepository noticeRepository;
    private final UserRepository userRepository;
    private final AesGcmService aesGcmService;

    public NoticeResponse create(CreateNoticeRequest request, UserPrincipal principal) {
        validatePublishWindow(request.publishFrom(), request.publishUntil());

        User creator = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Notice notice = Notice.builder()
                .title(request.title().trim())
                .body(request.body().trim())
                .status("PUBLISHED")
                .publishFrom(request.publishFrom())
                .publishUntil(request.publishUntil())
                .createdBy(creator)
                .build();

        return mapToResponse(noticeRepository.save(notice));
    }

    @Transactional(readOnly = true)
    public PageResponse<NoticeResponse> list(String status, Integer limit, Integer offset) {
        Pagination.Params pageParams = Pagination.resolve(limit, offset);
        String normalisedStatus = normaliseStatus(status);

        Page<Notice> page = noticeRepository.search(
                normalisedStatus,
                Pagination.toPageable(pageParams, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        return Pagination.fromPage(page, pageParams, this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<NoticeResponse> listPublic() {
        return noticeRepository.findCurrentlyPublished(OffsetDateTime.now())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoticeResponse getById(Long id) {
        return mapToResponse(findById(id));
    }

    public NoticeResponse update(Long id, UpdateNoticeRequest request) {
        validatePublishWindow(request.publishFrom(), request.publishUntil());

        Notice notice = findById(id);
        notice.setTitle(request.title().trim());
        notice.setBody(request.body().trim());
        notice.setPublishFrom(request.publishFrom());
        notice.setPublishUntil(request.publishUntil());

        return mapToResponse(noticeRepository.save(notice));
    }

    public NoticeResponse updateStatus(Long id, UpdateNoticeStatusRequest request) {
        Notice notice = findById(id);
        String nextStatus = request.status().trim().toUpperCase();

        if (nextStatus.equals(notice.getStatus())) {
            throw new ConflictException("Notice is already " + nextStatus);
        }

        notice.setStatus(nextStatus);
        return mapToResponse(noticeRepository.save(notice));
    }

    private Notice findById(Long id) {
        return noticeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notice not found with ID: " + id));
    }

    private String normaliseStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String value = status.trim().toUpperCase();
        if (!NOTICE_STATUSES.contains(value)) {
            throw new BadRequestException("status must be one of PUBLISHED, HIDDEN, REMOVED");
        }
        return value;
    }

    private void validatePublishWindow(OffsetDateTime from, OffsetDateTime until) {
        if (from != null && until != null && !until.isAfter(from)) {
            throw new BadRequestException("publishUntil must be after publishFrom");
        }
    }

    private NoticeResponse mapToResponse(Notice notice) {
        User creator = notice.getCreatedBy();
        return new NoticeResponse(
                notice.getId(),
                notice.getTitle(),
                notice.getBody(),
                notice.getStatus(),
                notice.getPublishFrom(),
                notice.getPublishUntil(),
                creator != null ? creator.getId() : null,
                creator != null ? aesGcmService.decrypt(creator.getFullNameEnc()) : null,
                notice.getCreatedAt(),
                notice.getUpdatedAt()
        );
    }
}
