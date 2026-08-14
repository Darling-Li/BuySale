package com.rice.trade.mapper;

import com.rice.trade.entity.InventoryTransaction;
import com.rice.trade.enums.BusinessType;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface InventoryTransactionMapper {

    @Insert("""
            insert into inventory_transactions (
                transaction_type, business_type, business_id,
                product_type, product_name, warehouse_id,
                weight_jin, price_per_jin, occurred_at, remark
            )
            values (
                #{transactionType}, #{businessType}, #{businessId},
                #{productType}, #{productName}, #{warehouse.id},
                #{weightJin}, #{pricePerJin}, #{occurredAt}, #{remark}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(InventoryTransaction transaction);

    @Delete("delete from inventory_transactions where business_type = #{businessType} and business_id = #{businessId}")
    int deleteByBusiness(@Param("businessType") BusinessType businessType, @Param("businessId") Long businessId);

    @Select("""
            select id, transaction_type, weight_jin, price_per_jin, occurred_at
            from inventory_transactions
            where warehouse_id = #{warehouseId}
              and product_type = #{productType}
              and product_name = #{productName}
            order by occurred_at asc, id asc
            """)
    @Results({
            @Result(id = true, property = "id", column = "id"),
            @Result(property = "transactionType", column = "transaction_type"),
            @Result(property = "weightJin", column = "weight_jin"),
            @Result(property = "pricePerJin", column = "price_per_jin"),
            @Result(property = "occurredAt", column = "occurred_at")
    })
    List<InventoryTransaction> findLedgerByScope(
            @Param("warehouseId") Long warehouseId,
            @Param("productType") String productType,
            @Param("productName") String productName
    );
}
