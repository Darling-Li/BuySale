package com.rice.trade.mapper;

import com.rice.trade.entity.Product;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductMapper {
    List<Product> search(@Param("productType") String productType, @Param("enabledOnly") boolean enabledOnly);

    Product findById(@Param("id") Long id);

    Product findByTypeAndName(@Param("productType") String productType, @Param("name") String name);

    int insert(Product product);

    int update(Product product);

    int deleteByIds(@Param("ids") List<Long> ids);
}
