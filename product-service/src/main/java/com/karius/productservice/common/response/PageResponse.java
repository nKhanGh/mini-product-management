package com.karius.productservice.common.response;

import lombok.Builder;

import java.util.List;

@Builder
public record PageResponse<T>(
        List<T> content,
        String nextCursor,
        boolean hasNext,
        int size
) {
}