package com.rice.trade.mapper;

import com.rice.trade.dto.MonthlyAggregateRow;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DashboardMapper {

    List<MonthlyAggregateRow> aggregatePurchases(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("productType") String productType
    );

    List<MonthlyAggregateRow> aggregateSales(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("productType") String productType
    );
}
