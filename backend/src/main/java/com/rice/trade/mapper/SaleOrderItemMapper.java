package com.rice.trade.mapper;

import com.rice.trade.entity.SaleOrderItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SaleOrderItemMapper {

    List<SaleOrderItem> findBySaleOrderId(@Param("saleOrderId") Long saleOrderId);

    int insert(SaleOrderItem item);

    int deleteBySaleOrderId(@Param("saleOrderId") Long saleOrderId);
}
