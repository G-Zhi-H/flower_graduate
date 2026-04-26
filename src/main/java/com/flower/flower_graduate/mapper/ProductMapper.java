package com.flower.flower_graduate.mapper;

import com.flower.flower_graduate.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ProductMapper {

    @Select("SELECT * FROM product ORDER BY id DESC")
    List<Product> findAll();

    @Select("SELECT * FROM product WHERE category = #{category} ORDER BY id DESC")
    List<Product> findByCategory(String category);

    @Select("SELECT * FROM product WHERE id = #{id}")
    Product findById(Integer id);

    @Insert("INSERT INTO product (name, price, stock, category, image_url, description) " +
            "VALUES (#{name}, #{price}, #{stock}, #{category}, #{imageUrl}, #{description})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Product product);

    @Update("UPDATE product SET name=#{name}, price=#{price}, stock=#{stock}, category=#{category}, " +
            "image_url=#{imageUrl}, description=#{description} WHERE id=#{id}")
    int update(Product product);

    @Delete("DELETE FROM product WHERE id = #{id}")
    int deleteById(Integer id);

    @Update("UPDATE product SET stock = stock - #{quantity} WHERE id = #{id} AND stock >= #{quantity}")
    int reduceStock(@Param("id") Integer id, @Param("quantity") Integer quantity);

    @Select("SELECT * FROM product WHERE stock < #{threshold} ORDER BY stock ASC")
    List<Product> findLowStock(Integer threshold);

    @Select("<script>" +
            "SELECT COUNT(*) FROM product " +
            "<where>" +
            "  <if test='category != null and category != \"\"'>category = #{category}</if>" +
            "</where>" +
            "</script>")
    Long countByCategory(@Param("category") String category);

    @Select("<script>" +
            "SELECT * FROM product " +
            "<where>" +
            "  <if test='category != null and category != \"\"'>category = #{category}</if>" +
            "</where>" +
            "ORDER BY id DESC LIMIT #{offset}, #{size}" +
            "</script>")
    List<Product> pageByCategory(@Param("category") String category,
                                 @Param("offset") Integer offset,
                                 @Param("size") Integer size);
}