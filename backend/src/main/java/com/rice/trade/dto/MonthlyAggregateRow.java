package com.rice.trade.dto;

import java.math.BigDecimal;

public record MonthlyAggregateRow(
        Integer year,
        Integer month,
        BigDecimal weightJin,
        BigDecimal amount
) {
}
