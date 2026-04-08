package com.flower.flower_graduate.mapper;

import com.flower.flower_graduate.entity.Order;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface OrderMapper {

    @Insert("INSERT INTO order (user_id, total_amount, status) VALUES (#{userId}, #{totalAmount}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Order order);

    @Select("SELECT * FROM order WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<Order> findByUserId(Integer userId);

    @Select("SELECT * FROM order WHERE id = #{id}")
    Order findById(Integer id);
}