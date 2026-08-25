package com.rice.trade.mapper;

import com.rice.trade.entity.SaleSettlement;
import java.math.BigDecimal;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SaleSettlementMapper {

    List<SaleSettlement> findBySaleOrderId(@Param("saleOrderId") Long saleOrderId);

    BigDecimal sumAmountBySaleOrderId(@Param("saleOrderId") Long saleOrderId);

    BigDecimal sumAmountByPurchaseOrderId(@Param("purchaseOrderId") Long purchaseOrderId);

    int insert(SaleSettlement settlement);
}
