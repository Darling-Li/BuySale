package com.rice.trade.mapper;

import com.rice.trade.entity.CustomerCompany;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CustomerCompanyMapper {

    List<CustomerCompany> findAll();

    CustomerCompany findById(@Param("id") Long id);

    CustomerCompany findByCompanyName(@Param("companyName") String companyName);

    CustomerCompany findByContactPhone(@Param("contactPhone") String contactPhone);

    int insert(CustomerCompany company);

    int update(CustomerCompany company);

    int deleteByIds(@Param("ids") List<Long> ids);
}
