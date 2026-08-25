package com.rice.trade.service;

import com.rice.trade.dto.MonthlyAggregateRow;
import com.rice.trade.dto.MonthlyTrendItem;
import com.rice.trade.dto.MonthlyTrendResponse;
import com.rice.trade.mapper.DashboardMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final DashboardMapper dashboardMapper;
    private final ProductCategoryService productCategoryService;

    public DashboardService(
            DashboardMapper dashboardMapper,
            ProductCategoryService productCategoryService
    ) {
        this.dashboardMapper = dashboardMapper;
        this.productCategoryService = productCategoryService;
    }

    @Transactional(readOnly = true)
    public MonthlyTrendResponse monthlyTrend(int year, String productType) {
        String normalizedProductType = productType == null || productType.isBlank()
                ? null
                : productCategoryService.requireEnabledCode(productType);
        LocalDate currentYearStart = LocalDate.of(year, 1, 1);
        LocalDate currentYearEnd = LocalDate.of(year, 12, 31);
        LocalDate trendStart = LocalDate.of(year - 1, 1, 1);

        List<MonthlyAggregateRow> purchases = dashboardMapper.aggregatePurchases(
                currentYearStart, currentYearEnd, normalizedProductType
        );
        List<MonthlyAggregateRow> sales = dashboardMapper.aggregateSales(
                trendStart, currentYearEnd, normalizedProductType
        );

        Map<YearMonth, BigDecimal> purchaseWeight = new HashMap<>();
        Map<YearMonth, BigDecimal> purchaseAmount = new HashMap<>();
        Map<YearMonth, BigDecimal> saleWeight = new HashMap<>();
        Map<YearMonth, BigDecimal> saleAmount = new HashMap<>();

        for (MonthlyAggregateRow purchase : purchases) {
            YearMonth month = YearMonth.of(purchase.year(), purchase.month());
            purchaseWeight.put(month, purchase.weightJin());
            purchaseAmount.put(month, purchase.amount());
        }

        for (MonthlyAggregateRow sale : sales) {
            YearMonth month = YearMonth.of(sale.year(), sale.month());
            saleWeight.put(month, sale.weightJin());
            saleAmount.put(month, sale.amount());
        }

        List<MonthlyTrendItem> items = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            YearMonth current = YearMonth.of(year, month);
            boolean hasCurrentSaleAmount = saleAmount.containsKey(current);
            BigDecimal currentSaleAmount = value(saleAmount, current);
            items.add(new MonthlyTrendItem(
                    month,
                    value(purchaseWeight, current),
                    value(purchaseAmount, current),
                    value(saleWeight, current),
                    currentSaleAmount,
                    hasCurrentSaleAmount ? rate(currentSaleAmount, value(saleAmount, current.minusYears(1))) : null,
                    hasCurrentSaleAmount ? rate(currentSaleAmount, value(saleAmount, current.minusMonths(1))) : null
            ));
        }

        return new MonthlyTrendResponse(
                year,
                normalizedProductType,
                normalizedProductType == null ? "全部" : productCategoryService.labelOf(normalizedProductType),
                items
        );
    }

    private BigDecimal value(Map<YearMonth, BigDecimal> map, YearMonth key) {
        return map.getOrDefault(key, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal rate(BigDecimal current, BigDecimal base) {
        if (base == null || base.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return current.subtract(base)
                .multiply(BigDecimal.valueOf(100))
                .divide(base, 2, RoundingMode.HALF_UP);
    }
}
