package com.rice.trade.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreatePurchaseItemRequest(
        @NotBlank(message = "货品类型不能为空")
        @Size(max = 32, message = "货品类型不能超过32个字符")
        String productType,

        @NotBlank(message = "货品名称不能为空")
        @Size(max = 80, message = "货品名称不能超过80个字符")
        String productName,

        @NotNull(message = "数量不能为空")
        @DecimalMin(value = "0.01", message = "数量必须大于0")
        BigDecimal quantity,

        @NotBlank(message = "单位不能为空")
        @Size(max = 20, message = "单位不能超过20个字符")
        String unitName,

        @NotNull(message = "单位换算不能为空")
        @DecimalMin(value = "0.0001", message = "单位换算必须大于0")
        BigDecimal unitToJin,

        @NotNull(message = "单位价格不能为空")
        @DecimalMin(value = "0.0001", message = "单位价格必须大于0")
        BigDecimal unitPrice,

        @NotNull(message = "重量不能为空")
        @DecimalMin(value = "0.01", message = "重量必须大于0")
        BigDecimal weightJin,

        @NotNull(message = "每斤价格不能为空")
        @DecimalMin(value = "0.0001", message = "每斤价格必须大于0")
        BigDecimal pricePerJin,

        @NotNull(message = "金额不能为空")
        @DecimalMin(value = "0.01", message = "金额必须大于0")
        BigDecimal totalAmount
) {
}
