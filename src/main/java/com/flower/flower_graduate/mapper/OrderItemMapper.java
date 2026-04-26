package com.flower.flower_graduate.mapper;

import com.flower.flower_graduate.entity.OrderItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderItemMapper {

    @Insert("INSERT INTO order_item (order_id, product_id, quantity, price) VALUES (#{orderId}, #{productId}, #{quantity}, #{price})")
    int insert(OrderItem orderItem);

    @Select("SELECT * FROM order_item WHERE order_id = #{orderId}")
    List<OrderItem> findByOrderId(Integer orderId);

    @Select("SELECT p.name AS name, SUM(oi.quantity) AS sales " +
            "FROM order_item oi JOIN product p ON oi.product_id = p.id " +
            "GROUP BY oi.product_id, p.name ORDER BY sales DESC LIMIT 5")
    List<Map<String, Object>> top5Products();

    @Select("SELECT p.category AS category, SUM(oi.quantity * oi.price) AS amount " +
            "FROM order_item oi JOIN product p ON oi.product_id = p.id " +
            "GROUP BY p.category ORDER BY amount DESC")
    List<Map<String, Object>> categorySales();
}