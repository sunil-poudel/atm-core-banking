package com.atm.cbs.common.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PageResponse<T>(boolean success, List<T> data, PaginationMeta pagination, ApiResponse.ResponseMeta meta) {
    public static <T> PageResponse<T> of(
            List<T> data, int pageNumber, int pageSize, long totalElements, int totalPages) {
        boolean hasNext = (pageNumber + 1) < totalPages;
        boolean hasPrevious = pageNumber > 0;
        PaginationMeta paginationMeta =
                new PaginationMeta(pageNumber, pageSize, totalElements, totalPages, hasNext, hasPrevious);
        ApiResponse.ResponseMeta responseMeta = new ApiResponse.ResponseMeta(
                UUID.randomUUID().toString(), Instant.now().toString());
        return new PageResponse<>(true, data, paginationMeta, responseMeta);
    }

    public record PaginationMeta(
            int pageNumber, int pageSize, long totalElements, int totalPages, boolean hasNext, boolean hasPrevious) {}
}
