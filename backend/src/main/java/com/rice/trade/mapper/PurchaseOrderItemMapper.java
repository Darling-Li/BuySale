package com.rice.trade.mapper;

import com.rice.trade.entity.PurchaseOrderItem;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PurchaseOrderItemMapper {

    @Select("select * from purchase_order_items where purchase_order_id = #{purchaseOrderId} order by id asc")
    List<PurchaseOrderItem> findByPurchaseOrderId(@Param("purchaseOrderId") Long purchaseOrderId);

    @Insert("""
            insert into purchase_order_items (
                purchase_order_id, product_type, product_name, quantity, unit_name, unit_to_jin,
                unit_price, weight_jin, price_per_jin, total_amount, created_at, updated_at
            ) values (
                #{purchaseOrderId}, #{productType}, #{productName}, #{quantity}, #{unitName}, #{unitToJin},
                #{unitPrice}, #{weightJin}, #{pricePerJin}, #{totalAmount}, now(), now()
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(PurchaseOrderItem item);

    @Delete("delete from purchase_order_items where purchase_order_id = #{purchaseOrderId}")
    int deleteByPurchaseOrderId(@Param("purchaseOrderId") Long purchaseOrderId);
}
