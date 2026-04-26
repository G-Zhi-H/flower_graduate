package com.flower.flower_graduate.mapper;

import com.flower.flower_graduate.entity.Cart;
import org.apache.ibatis.annotations.*;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface CartMapper {

    @Select("SELECT * FROM cart WHERE user_id = #{userId}")
    List<Cart> findByUserId(Integer userId);

    @Select("SELECT * FROM cart WHERE user_id = #{userId} AND product_id = #{productId} LIMIT 1")
    Cart findByUserIdAndProductId(@Param("userId") Integer userId, @Param("productId") Integer productId);

    @Insert("INSERT INTO cart (user_id, product_id, quantity) VALUES (#{userId}, #{productId}, #{quantity})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Cart cart);

    @Update("UPDATE cart SET quantity = quantity + #{quantity} WHERE id = #{id}")
    int increaseQuantity(@Param("id") Integer id, @Param("quantity") Integer quantity);

    @Delete("DELETE FROM cart WHERE id = #{id}")
    int deleteById(Integer id);

    @Delete("DELETE FROM cart WHERE user_id = #{userId}")
    int deleteByUserId(Integer userId);
}