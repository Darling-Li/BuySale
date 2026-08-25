package com.rice.trade.mapper;

import com.rice.trade.entity.PurchaseOrderItem;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PurchaseOrderItemMapper {

    List<PurchaseOrderItem> findByPurchaseOrderId(@Param("purchaseOrderId") Long purchaseOrderId);

    int insert(PurchaseOrderItem item);

    int deleteByPurchaseOrderId(@Param("purchaseOrderId") Long purchaseOrderId);
}
