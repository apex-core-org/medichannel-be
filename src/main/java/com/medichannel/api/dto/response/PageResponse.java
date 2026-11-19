package com.medichannel.api.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PageResponse<T> {

    private List<T> items;
    private int limit;
    private int offset;
    private long total;
}
