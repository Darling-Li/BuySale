package com.rice.trade.mapper;

import com.rice.trade.entity.SaleOrderItem;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SaleOrderItemMapper {

    @Select("select * from sale_order_items where sale_order_id = #{saleOrderId} order by id asc")
    List<SaleOrderItem> findBySaleOrderId(@Param("saleOrderId") Long saleOrderId);

    @Insert("""
            insert into sale_order_items (
                sale_order_id, inventory_item_id, product_type, product_name, quantity, unit_name, unit_to_jin,
                unit_price, weight_jin, price_per_jin, total_amount, created_at, updated_at
            ) values (
                #{saleOrderId}, #{inventoryItemId}, #{productType}, #{productName}, #{quantity}, #{unitName}, #{unitToJin},
                #{unitPrice}, #{weightJin}, #{pricePerJin}, #{totalAmount}, now(), now()
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SaleOrderItem item);

    @Delete("delete from sale_order_items where sale_order_id = #{saleOrderId}")
    int deleteBySaleOrderId(@Param("saleOrderId") Long saleOrderId);
}
