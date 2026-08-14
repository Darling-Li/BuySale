package com.rice.trade.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CreatePurchaseRequest(
        @NotNull(message = "仓库不能为空") Long warehouseId,
        @NotBlank(message = "客户姓名不能为空") @Size(max = 80, message = "客户姓名不能超过80个字符") String counterpartyName,
        @Size(max = 30, message = "电话不能超过30个字符") String counterpartyPhone,
        @Size(max = 40, message = "省份不能超过40个字符") String counterpartyProvince,
        @Size(max = 60, message = "城市不能超过60个字符") String counterpartyCity,
        @Size(max = 80, message = "区县不能超过80个字符") String counterpartyCounty,
        @Size(max = 255, message = "详细地址不能超过255个字符") String counterpartyAddressDetail,
        @NotEmpty(message = "请至少添加一项货品") @Size(max = 100, message = "一张采购单最多100项货品") List<@Valid CreatePurchaseItemRequest> items,
        @NotNull(message = "采购日期不能为空") LocalDate purchasedAt,
        @Size(max = 100, message = "最多可抵扣100笔销售单") List<Long> saleOrderIds,
        @DecimalMin(value = "0.01", message = "抵扣金额必须大于0") BigDecimal offsetAmount,
        @Size(max = 500, message = "备注不能超过500个字符") String remark
) {
}
