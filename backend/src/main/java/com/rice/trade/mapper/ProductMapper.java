package com.rice.trade.mapper;

import com.rice.trade.entity.Product;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProductMapper {
    @Select("""
            <script>
            select * from products where 1 = 1
            <if test="productType != null">and product_type = #{productType}</if>
            <if test="enabledOnly">and enabled = true</if>
            order by product_type asc, name asc, id asc
            </script>
            """)
    List<Product> search(@Param("productType") String productType, @Param("enabledOnly") boolean enabledOnly);

    @Select("select * from products where id = #{id}") Product findById(Long id);
    @Select("select * from products where product_type = #{productType} and name = #{name}") Product findByTypeAndName(@Param("productType") String productType, @Param("name") String name);
    @Insert("insert into products (product_type, name, enabled, created_at, updated_at) values (#{productType}, #{name}, #{enabled}, now(), now())") @Options(useGeneratedKeys = true, keyProperty = "id") int insert(Product product);
    @Update("update products set product_type = #{productType}, name = #{name}, enabled = #{enabled}, updated_at = now() where id = #{id}") int update(Product product);
    @Delete("""
            <script>delete from products where id in <foreach collection="ids" item="id" open="(" close=")" separator=",">#{id}</foreach></script>
            """) int deleteByIds(@Param("ids") List<Long> ids);
}
