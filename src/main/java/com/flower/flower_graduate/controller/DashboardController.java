package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.mapper.OrderItemMapper;
import com.flower.flower_graduate.mapper.OrderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        Map<String, Object> result = new HashMap<>();
        result.put("salesTrend", orderMapper.salesTrend());
        result.put("topProducts", orderItemMapper.top5Products());
        result.put("statusRatio", orderMapper.statusRatio());
        result.put("categorySales", orderItemMapper.categorySales());
        result.put("monthlyOrders", orderMapper.monthlyOrders());
        result.put("totalSales", orderMapper.totalSales());
        result.put("totalOrders", orderMapper.totalOrders());
        result.put("paidOrders", orderMapper.countByStatus("paid"));
        return result;
    }
}
