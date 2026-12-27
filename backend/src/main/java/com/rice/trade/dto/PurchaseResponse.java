package com.rice.trade.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseResponse(
        Long id,
        String orderNo,
        Long warehouseId,
        String warehouseName,
        String counterpartyName,
        String counterpartyPhone,
        String counterpartyProvince,
        String counterpartyCity,
        String counterpartyCounty,
        String counterpartyAddressDetail,
        String counterpartyAddressDisplay,
        BigDecimal totalAmount,
        BigDecimal offsetAmount,
        BigDecimal cashPayableAmount,
        List<PurchaseItemResponse> items,
        LocalDate purchasedAt,
        String remark,
        LocalDateTime createdAt
) {
}
