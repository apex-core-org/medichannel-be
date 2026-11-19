package com.medichannel.api.common.pagination;

import com.medichannel.api.common.OffsetLimitRequest;
import com.medichannel.api.dto.response.PageResponse;
import com.medichannel.api.exceptions.BadRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.function.Function;

/**
 * Shared limit/offset pagination helpers for list endpoints.
 */
public final class Pagination {

    public static final int DEFAULT_LIMIT = 20;
    public static final int MAX_LIMIT = 50;

    private Pagination() {
    }

    public record Params(int limit, int offset) {
    }

    public static Params resolve(Integer limit, Integer offset) {
        return new Params(resolveLimit(limit), resolveOffset(offset));
    }

    public static int resolveLimit(Integer limit) {
        int value = limit == null ? DEFAULT_LIMIT : limit;
        if (value < 1) {
            throw new BadRequestException("limit must be >= 1");
        }
        return Math.min(value, MAX_LIMIT);
    }

    public static int resolveOffset(Integer offset) {
        int value = offset == null ? 0 : offset;
        if (value < 0) {
            throw new BadRequestException("offset must be >= 0");
        }
        return value;
    }

    public static Pageable toPageable(Params params, Sort sort) {
        return new OffsetLimitRequest(params.offset(), params.limit(), sort);
    }

    public static <T> PageResponse<T> of(List<T> items, Params params, long total) {
        return PageResponse.<T>builder()
                .items(items)
                .limit(params.limit())
                .offset(params.offset())
                .total(total)
                .build();
    }

    public static <E, T> PageResponse<T> fromPage(Page<E> page, Params params, Function<E, T> mapper) {
        List<T> items = page.getContent().stream().map(mapper).toList();
        return of(items, params, page.getTotalElements());
    }
}
