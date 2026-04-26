package com.flower.flower_graduate.entity;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Order {
    private Integer id;
    private Integer userId;
    private BigDecimal totalAmount;
    private String status;
    private String deliveryAddress;
    private String receiverName;
    private String receiverPhone;
    private LocalDateTime deliveryTime;
    private LocalDateTime createTime;
}