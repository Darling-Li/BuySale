package com.rice.trade.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerCompanyRequest(
        @NotBlank(message = "客户类型不能为空")
        @Pattern(regexp = "^(COMPANY|PERSONAL)$", message = "客户类型不支持")
        String customerType,

        @NotBlank(message = "客户名称不能为空")
        @Size(max = 120, message = "客户名称不能超过120个字符")
        String companyName,

        @NotBlank(message = "联系人不能为空")
        @Size(max = 60, message = "联系人不能超过60个字符")
        String contactName,

        @NotBlank(message = "手机号不能为空")
        @Size(max = 30, message = "手机号不能超过30个字符")
        String contactPhone,

        @Size(max = 255, message = "地址不能超过255个字符")
        String address
) {
}
