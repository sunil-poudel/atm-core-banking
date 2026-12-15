package com.atm.cbs.common.api;

import java.time.Instant;
import java.util.UUID;

public record ApiResponse<T>(boolean success, T data, ResponseMeta meta) {
    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(
                true,
                data,
                new ResponseMeta(UUID.randomUUID().toString(), Instant.now().toString()));
    }

    public static <T> ApiResponse<T> of(T data, String correlationId) {
        return new ApiResponse<>(
                true, data, new ResponseMeta(correlationId, Instant.now().toString()));
    }

    public record ResponseMeta(String correlationId, String timestamp) {}
}
