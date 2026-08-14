package com.rice.trade.dto;

import java.math.BigDecimal;

public record PurchaseItemResponse(
        Long id,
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
