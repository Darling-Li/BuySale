package com.rice.trade.mapper;

import com.rice.trade.entity.SystemRole;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SystemRoleMapper {

    List<SystemRole> findAll();

    SystemRole findById(@Param("id") Long id);

    SystemRole findByCode(@Param("code") String code);

    int insert(SystemRole role);

    int update(SystemRole role);
}
