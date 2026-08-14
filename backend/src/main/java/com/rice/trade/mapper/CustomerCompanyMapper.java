package com.rice.trade.mapper;

import com.rice.trade.entity.CustomerCompany;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CustomerCompanyMapper {

    @Select("select * from customer_companies order by customer_type asc, company_name asc, id asc")
    List<CustomerCompany> findAll();

    @Select("select * from customer_companies where id = #{id}")
    CustomerCompany findById(Long id);

    @Select("select * from customer_companies where company_name = #{companyName}")
    CustomerCompany findByCompanyName(@Param("companyName") String companyName);

    @Select("select * from customer_companies where contact_phone = #{contactPhone}")
    CustomerCompany findByContactPhone(@Param("contactPhone") String contactPhone);

    @Insert("""
            insert into customer_companies (
                customer_type, company_name, contact_name, contact_phone, address, created_at, updated_at
            ) values (
                #{customerType}, #{companyName}, #{contactName}, #{contactPhone}, #{address}, now(), now()
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(CustomerCompany company);

    @Update("""
            update customer_companies
            set customer_type = #{customerType}, company_name = #{companyName}, contact_name = #{contactName},
                contact_phone = #{contactPhone}, address = #{address}, updated_at = now()
            where id = #{id}
            """)
    int update(CustomerCompany company);

    @Delete("""
            <script>
            delete from customer_companies where id in
            <foreach collection="ids" item="id" open="(" close=")" separator=",">#{id}</foreach>
            </script>
            """)
    int deleteByIds(@Param("ids") List<Long> ids);
}
