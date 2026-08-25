package com.rice.trade.mapper;

import com.rice.trade.entity.ProductUnit;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductUnitMapper {

    List<ProductUnit> listAll();

    List<ProductUnit> listEnabled();

    ProductUnit findById(Long id);

    ProductUnit findByName(@Param("name") String name);

    int insert(ProductUnit unit);

    int update(ProductUnit unit);

    int deleteByIds(@Param("ids") List<Long> ids);
}
