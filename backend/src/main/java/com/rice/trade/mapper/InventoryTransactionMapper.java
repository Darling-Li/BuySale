package com.rice.trade.mapper;

import com.rice.trade.entity.InventoryTransaction;
import com.rice.trade.enums.BusinessType;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryTransactionMapper {

    int insert(InventoryTransaction transaction);

    int deleteByBusiness(@Param("businessType") BusinessType businessType, @Param("businessId") Long businessId);

    List<InventoryTransaction> findLedgerByScopeForUpdate(
            @Param("warehouseId") Long warehouseId,
            @Param("productType") String productType,
            @Param("productName") String productName
    );
}
