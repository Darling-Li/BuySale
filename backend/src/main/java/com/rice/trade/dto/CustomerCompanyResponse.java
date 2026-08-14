package com.rice.trade.dto;

import java.time.LocalDateTime;

public record CustomerCompanyResponse(
        Long id,
        String customerType,
        String companyName,
        String contactName,
        String contactPhone,
        String address,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
