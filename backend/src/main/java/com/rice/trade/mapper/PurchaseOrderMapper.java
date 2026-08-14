package com.rice.trade.mapper;

import com.rice.trade.entity.PurchaseOrder;
import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Many;
import org.apache.ibatis.annotations.One;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.ResultMap;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PurchaseOrderMapper {
    @Select("""
            <script>
            select po.* from purchase_orders po where 1 = 1
            <if test="productType != null">
              and exists (select 1 from purchase_order_items item where item.purchase_order_id = po.id and item.product_type = #{productType})
            </if>
            <if test="warehouseId != null">and po.warehouse_id = #{warehouseId}</if>
            <if test="keyword != null">
              and (lower(po.counterparty_name) like lower(concat('%', #{keyword}, '%'))
                or po.counterparty_phone like concat('%', #{keyword}, '%')
                or exists (select 1 from purchase_order_items item where item.purchase_order_id = po.id and lower(item.product_name) like lower(concat('%', #{keyword}, '%'))))
            </if>
            order by po.purchased_at desc, po.id desc
            </script>
            """)
    @ResultMap("purchaseOrderMap")
    List<PurchaseOrder> search(@Param("productType") String productType, @Param("warehouseId") Long warehouseId, @Param("keyword") String keyword);

    @Select("select * from purchase_orders where id = #{id}")
    @Results(id = "purchaseOrderMap", value = {
            @Result(id = true, property = "id", column = "id"),
            @Result(property = "warehouse", column = "warehouse_id", one = @One(select = "com.rice.trade.mapper.WarehouseMapper.findById")),
            @Result(property = "items", column = "id", many = @Many(select = "com.rice.trade.mapper.PurchaseOrderItemMapper.findByPurchaseOrderId"))
    })
    PurchaseOrder findById(Long id);

    @Select("select * from purchase_orders where counterparty_phone = #{phone} order by purchased_at desc, id desc")
    @ResultMap("purchaseOrderMap")
    List<PurchaseOrder> findByCounterpartyPhone(@Param("phone") String phone);

    @Select("select * from purchase_orders where counterparty_name = #{name} order by purchased_at desc, id desc")
    @ResultMap("purchaseOrderMap")
    List<PurchaseOrder> findByCounterpartyName(@Param("name") String name);

    @Select("""
            <script>
            select po.* from purchase_orders po where po.purchased_at between #{startDate} and #{endDate}
            <if test="productType != null">
              and exists (select 1 from purchase_order_items item where item.purchase_order_id = po.id and item.product_type = #{productType})
            </if>
            </script>
            """)
    @ResultMap("purchaseOrderMap")
    List<PurchaseOrder> findForTrend(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, @Param("productType") String productType);

    @Insert("""
            insert into purchase_orders (
                warehouse_id, counterparty_name, counterparty_phone, counterparty_province,
                counterparty_city, counterparty_county, counterparty_address_detail,
                total_amount, purchased_at, remark, created_at, updated_at
            ) values (
                #{warehouse.id}, #{counterpartyName}, #{counterpartyPhone}, #{counterpartyProvince},
                #{counterpartyCity}, #{counterpartyCounty}, #{counterpartyAddressDetail},
                #{totalAmount}, #{purchasedAt}, #{remark}, now(), now()
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(PurchaseOrder order);

    @Update("""
            update purchase_orders
            set warehouse_id = #{warehouse.id},
                counterparty_name = #{counterpartyName},
                counterparty_phone = #{counterpartyPhone},
                counterparty_province = #{counterpartyProvince},
                counterparty_city = #{counterpartyCity},
                counterparty_county = #{counterpartyCounty},
                counterparty_address_detail = #{counterpartyAddressDetail},
                total_amount = #{totalAmount},
                purchased_at = #{purchasedAt},
                remark = #{remark},
                updated_at = now()
            where id = #{id}
            """)
    int update(PurchaseOrder order);
}
