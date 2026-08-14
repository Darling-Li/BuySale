package com.rice.trade.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record CreateSaleRequest(
        @NotNull(message = "出库仓库不能为空") Long warehouseId,
        @Size(max = 20, message = "客户类型不能超过20个字符") String buyerType,
        @NotBlank(message = "客户姓名不能为空") @Size(max = 80, message = "客户姓名不能超过80个字符") String buyerName,
        @Size(max = 60, message = "联系人不能超过60个字符") String buyerContactName,
        @Size(max = 30, message = "电话不能超过30个字符") String buyerPhone,
        @Size(max = 40, message = "省份不能超过40个字符") String buyerProvince,
        @Size(max = 60, message = "城市不能超过60个字符") String buyerCity,
        @Size(max = 80, message = "区县不能超过80个字符") String buyerCounty,
        @Size(max = 255, message = "详细地址不能超过255个字符") String buyerAddressDetail,
        @NotEmpty(message = "请至少添加一项货品") @Size(max = 100, message = "一张销售单最多100项货品") List<@Valid CreateSaleItemRequest> items,
        @NotNull(message = "销售日期不能为空") LocalDate soldAt,
        @Size(max = 500, message = "备注不能超过500个字符") String remark
) {
}
