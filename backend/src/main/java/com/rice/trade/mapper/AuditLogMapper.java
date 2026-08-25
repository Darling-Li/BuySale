package com.rice.trade.mapper;

import com.rice.trade.entity.AuditLog;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuditLogMapper {

    int insert(AuditLog auditLog);

    List<AuditLog> findRecent();
}
