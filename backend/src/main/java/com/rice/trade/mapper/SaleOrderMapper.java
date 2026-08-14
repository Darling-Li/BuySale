package com.rice.trade.mapper;

import com.rice.trade.entity.SaleOrder;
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
public interface SaleOrderMapper {
    @Select("""
            <script>
            select so.* from sale_orders so where 1 = 1
            <if test="productType != null">
              and exists (select 1 from sale_order_items item where item.sale_order_id = so.id and item.product_type = #{productType})
            </if>
            <if test="warehouseId != null">and so.warehouse_id = #{warehouseId}</if>
            <if test="keyword != null">
              and (lower(so.buyer_name) like lower(concat('%', #{keyword}, '%'))
                or so.buyer_phone like concat('%', #{keyword}, '%')
                or exists (select 1 from sale_order_items item where item.sale_order_id = so.id and lower(item.product_name) like lower(concat('%', #{keyword}, '%'))))
            </if>
            order by so.sold_at desc, so.id desc
            </script>
            """)
    @ResultMap("saleOrderMap")
    List<SaleOrder> search(@Param("productType") String productType, @Param("warehouseId") Long warehouseId, @Param("keyword") String keyword);

    @Select("select * from sale_orders where id = #{id}")
    @Results(id = "saleOrderMap", value = {
            @Result(id = true, property = "id", column = "id"),
            @Result(property = "warehouse", column = "warehouse_id", one = @One(select = "com.rice.trade.mapper.WarehouseMapper.findById")),
            @Result(property = "items", column = "id", many = @Many(select = "com.rice.trade.mapper.SaleOrderItemMapper.findBySaleOrderId"))
    })
    SaleOrder findById(Long id);

    @Select("select * from sale_orders where buyer_phone = #{phone} order by sold_at desc, id desc")
    @ResultMap("saleOrderMap")
    List<SaleOrder> findByBuyerPhone(@Param("phone") String phone);

    @Select("select * from sale_orders where buyer_phone = #{phone} and buyer_type = #{buyerType} order by sold_at desc, id desc")
    @ResultMap("saleOrderMap")
    List<SaleOrder> findByBuyerPhoneAndType(@Param("phone") String phone, @Param("buyerType") String buyerType);

    @Select("select * from sale_orders where buyer_name = #{name} order by sold_at desc, id desc")
    @ResultMap("saleOrderMap")
    List<SaleOrder> findByBuyerName(@Param("name") String name);

    @Select("select * from sale_orders where buyer_name = #{name} and buyer_type = #{buyerType} order by sold_at desc, id desc")
    @ResultMap("saleOrderMap")
    List<SaleOrder> findByBuyerNameAndType(@Param("name") String name, @Param("buyerType") String buyerType);

    @Select("""
            <script>
            select so.* from sale_orders so where so.sold_at between #{startDate} and #{endDate}
            <if test="productType != null">
              and exists (select 1 from sale_order_items item where item.sale_order_id = so.id and item.product_type = #{productType})
            </if>
            </script>
            """)
    @ResultMap("saleOrderMap")
    List<SaleOrder> findForTrend(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, @Param("productType") String productType);

    @Insert("""
            insert into sale_orders (
                warehouse_id, buyer_type, buyer_name, buyer_contact_name, buyer_phone,
                buyer_province, buyer_city, buyer_county, buyer_address_detail,
                total_amount, sold_at, remark, created_at, updated_at
            ) values (
                #{warehouse.id}, #{buyerType}, #{buyerName}, #{buyerContactName}, #{buyerPhone},
                #{buyerProvince}, #{buyerCity}, #{buyerCounty}, #{buyerAddressDetail},
                #{totalAmount}, #{soldAt}, #{remark}, now(), now()
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(SaleOrder order);

    @Update("""
            update sale_orders
            set warehouse_id = #{warehouse.id},
                buyer_type = #{buyerType},
                buyer_name = #{buyerName},
                buyer_contact_name = #{buyerContactName},
                buyer_phone = #{buyerPhone},
                buyer_province = #{buyerProvince},
                buyer_city = #{buyerCity},
                buyer_county = #{buyerCounty},
                buyer_address_detail = #{buyerAddressDetail},
                total_amount = #{totalAmount},
                sold_at = #{soldAt},
                remark = #{remark},
                updated_at = now()
            where id = #{id}
            """)
    int update(SaleOrder order);
}
