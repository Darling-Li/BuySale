package com.rice.trade.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OrderNumberMapper {
    void increment(@Param("prefix") String prefix);

    int current(@Param("prefix") String prefix);
}
