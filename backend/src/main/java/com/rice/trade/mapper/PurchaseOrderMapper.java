package com.rice.trade.mapper;

import com.rice.trade.entity.PurchaseOrder;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PurchaseOrderMapper {
    List<PurchaseOrder> searchPage(
            @Param("productType") String productType,
            @Param("warehouseId") Long warehouseId,
            @Param("keyword") String keyword,
            @Param("offset") long offset,
            @Param("size") int size
    );

    long countSearch(
            @Param("productType") String productType,
            @Param("warehouseId") Long warehouseId,
            @Param("keyword") String keyword
    );

    PurchaseOrder findById(@Param("id") Long id);

    List<PurchaseOrder> findByCounterpartyPhone(@Param("phone") String phone);

    List<PurchaseOrder> findByCounterpartyName(@Param("name") String name);

    int insert(PurchaseOrder order);

    int update(PurchaseOrder order);
}
