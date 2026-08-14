package com.rice.trade.dto;

import java.math.BigDecimal;

public record SaleItemResponse(
        Long id,
        Long inventoryItemId,
        String productType,
        String productTypeLabel,
        String productName,
        BigDecimal quantity,
        String unitName,
        BigDecimal unitToJin,
        BigDecimal unitPrice,
        BigDecimal weightJin,
        BigDecimal pricePerJin,
        BigDecimal totalAmount
) {
}
