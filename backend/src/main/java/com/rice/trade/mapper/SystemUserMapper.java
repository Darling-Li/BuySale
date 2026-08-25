package com.rice.trade.mapper;

import com.rice.trade.entity.SystemUser;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SystemUserMapper {

    List<SystemUser> findAll();

    SystemUser findById(@Param("id") Long id);

    SystemUser findByUsername(@Param("username") String username);

    List<String> findRoleCodesByUserId(@Param("userId") Long userId);

    int insert(SystemUser user);

    int updateBasic(SystemUser user);

    int updatePassword(SystemUser user);

    int deleteRoles(@Param("userId") Long userId);

    int deleteRolesByUserIds(@Param("userIds") List<Long> userIds);

    int insertRole(@Param("userId") Long userId, @Param("roleCode") String roleCode);

    int deleteByIds(@Param("ids") List<Long> ids);
}
