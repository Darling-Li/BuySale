package com.rice.trade.mapper;

import com.rice.trade.entity.SaleOrder;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SaleOrderMapper {
    List<SaleOrder> search(@Param("productType") String productType, @Param("warehouseId") Long warehouseId, @Param("keyword") String keyword);

    List<SaleOrder> searchPage(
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

    SaleOrder findById(@Param("id") Long id);

    SaleOrder findByIdForUpdate(@Param("id") Long id);

    List<SaleOrder> findByBuyerPhone(@Param("phone") String phone);

    List<SaleOrder> findByBuyerPhoneAndType(@Param("phone") String phone, @Param("buyerType") String buyerType);

    List<SaleOrder> findByBuyerName(@Param("name") String name);

    List<SaleOrder> findByBuyerNameAndType(@Param("name") String name, @Param("buyerType") String buyerType);

    int insert(SaleOrder order);

    int update(SaleOrder order);
}
