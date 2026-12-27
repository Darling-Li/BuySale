package com.rice.trade.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SaleResponse(
        Long id,
        String orderNo,
        Long warehouseId,
        String warehouseName,
        String buyerType,
        String buyerName,
        String buyerContactName,
        String buyerPhone,
        String buyerProvince,
        String buyerCity,
        String buyerCounty,
        String buyerAddressDetail,
        String buyerAddressDisplay,
        BigDecimal totalAmount,
        BigDecimal settledAmount,
        BigDecimal unsettledAmount,
        String settlementStatus,
        String settlementStatusLabel,
        String settlementChannels,
        List<SaleSettlementResponse> settlements,
        List<SaleItemResponse> items,
        LocalDate soldAt,
        String remark,
        LocalDateTime createdAt
) {
}
