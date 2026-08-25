package com.rice.trade.mapper;

import com.rice.trade.entity.ProductCategory;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductCategoryMapper {

    List<ProductCategory> listAll();

    List<ProductCategory> listEnabled();

    ProductCategory findById(@Param("id") Long id);

    ProductCategory findByCode(@Param("code") String code);

    int insert(ProductCategory category);

    int update(ProductCategory category);

    int deleteByIds(@Param("ids") List<Long> ids);
}
