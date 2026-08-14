package com.rice.trade.dto;

public record PurchaseCustomerProfileResponse(
        String counterpartyName,
        String counterpartyPhone,
        String counterpartyProvince,
        String counterpartyCity,
        String counterpartyCounty,
        String counterpartyAddressDetail
) {
}
