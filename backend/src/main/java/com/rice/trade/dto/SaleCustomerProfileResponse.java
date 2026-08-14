package com.rice.trade.dto;

public record SaleCustomerProfileResponse(
        String buyerName,
        String buyerContactName,
        String buyerPhone,
        String buyerProvince,
        String buyerCity,
        String buyerCounty,
        String buyerAddressDetail
) {
}
