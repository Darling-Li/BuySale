package com.rice.trade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank(message = "货品大类不能为空") @Size(max = 32, message = "货品大类不能超过32个字符") String productType,
        @NotBlank(message = "货品名称不能为空") @Size(max = 80, message = "货品名称不能超过80个字符") String name,
        Boolean enabled
) {
}
