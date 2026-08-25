package com.rice.trade.mapper;

import com.rice.trade.entity.Warehouse;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WarehouseMapper {

    List<Warehouse> findAll();

    Warehouse findById(@Param("id") Long id);

    int insert(Warehouse warehouse);

    int update(Warehouse warehouse);
}
