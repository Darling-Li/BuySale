package com.rice.trade.mapper;

import com.rice.trade.entity.InventoryItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryItemMapper {

    List<InventoryItem> search(
            @Param("productType") String productType,
            @Param("warehouseId") Long warehouseId,
            @Param("keyword") String keyword
    );

    InventoryItem findById(@Param("id") Long id);

    InventoryItem findByScope(
            @Param("warehouseId") Long warehouseId,
            @Param("productType") String productType,
            @Param("productName") String productName
    );

    InventoryItem findByScopeForUpdate(
            @Param("warehouseId") Long warehouseId,
            @Param("productType") String productType,
            @Param("productName") String productName
    );

    int increaseAtomic(
            @Param("warehouseId") Long warehouseId,
            @Param("productType") String productType,
            @Param("productName") String productName,
            @Param("weightJin") java.math.BigDecimal weightJin,
            @Param("pricePerJin") java.math.BigDecimal pricePerJin
    );

    int decreaseAtomic(
            @Param("warehouseId") Long warehouseId,
            @Param("productType") String productType,
            @Param("productName") String productName,
            @Param("weightJin") java.math.BigDecimal weightJin
    );

    int insert(InventoryItem item);

    int update(InventoryItem item);
}
