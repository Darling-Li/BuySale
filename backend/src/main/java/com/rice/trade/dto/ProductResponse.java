package com.rice.trade.dto;

import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String productType,
        String productTypeLabel,
        String name,
        boolean enabled,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
