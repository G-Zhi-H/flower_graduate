package com.flower.flower_graduate.mapper;

import com.flower.flower_graduate.entity.Order;
import org.apache.ibatis.annotations.*;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {

    @Insert("INSERT INTO `order` (user_id, total_amount, status) VALUES (#{userId}, #{totalAmount}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Order order);

    @Select("SELECT * FROM `order` WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<Order> findByUserId(Integer userId);

    @Select("SELECT * FROM `order` ORDER BY create_time DESC")
    List<Order> findAll();

    @Select("SELECT * FROM `order` WHERE id = #{id}")
    Order findById(Integer id);

    @Select("SELECT * FROM `order` WHERE id = #{id} AND user_id = #{userId} LIMIT 1")
    Order findByIdAndUserId(@Param("id") Integer id, @Param("userId") Integer userId);

    @Select("SELECT DATE(create_time) AS day, IFNULL(SUM(total_amount),0) AS total " +
            "FROM `order` GROUP BY DATE(create_time) ORDER BY day ASC")
    List<Map<String, Object>> salesTrend();

    @Select("SELECT status, COUNT(*) AS count FROM `order` GROUP BY status")
    List<Map<String, Object>> statusRatio();

    @Select("SELECT IFNULL(SUM(total_amount),0) FROM `order`")
    BigDecimal totalSales();

    @Update("UPDATE `order` SET status = #{status} WHERE id = #{orderId} AND user_id = #{userId}")
    int updateStatus(@Param("orderId") Integer orderId,
                     @Param("userId") Integer userId,
                     @Param("status") String status);

    @Update("UPDATE `order` SET status = #{status} WHERE id = #{orderId}")
    int updateStatusById(@Param("orderId") Integer orderId, @Param("status") String status);

    @Update("UPDATE `order` SET delivery_address = #{deliveryAddress}, receiver_name = #{receiverName}, " +
            "receiver_phone = #{receiverPhone}, delivery_time = #{deliveryTime} " +
            "WHERE id = #{orderId} AND user_id = #{userId}")
    int updateDeliveryInfo(@Param("orderId") Integer orderId,
                           @Param("userId") Integer userId,
                           @Param("deliveryAddress") String deliveryAddress,
                           @Param("receiverName") String receiverName,
                           @Param("receiverPhone") String receiverPhone,
                           @Param("deliveryTime") java.time.LocalDateTime deliveryTime);

    @Select("SELECT COUNT(*) FROM `order`")
    Long totalOrders();

    @Select("SELECT COUNT(*) FROM `order` WHERE status = #{status}")
    Long countByStatus(@Param("status") String status);

    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m') AS month, COUNT(*) AS count " +
            "FROM `order` GROUP BY DATE_FORMAT(create_time, '%Y-%m') ORDER BY month ASC")
    List<Map<String, Object>> monthlyOrders();
}