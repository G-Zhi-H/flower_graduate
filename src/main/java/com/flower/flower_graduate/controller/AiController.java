package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.entity.Product;
import com.flower.flower_graduate.mapper.OrderItemMapper;
import com.flower.flower_graduate.mapper.OrderMapper;
import com.flower.flower_graduate.mapper.ProductMapper;
import com.flower.flower_graduate.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    @Autowired
    private AiService aiService;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @GetMapping("/status")
    public Map<String, Object> status(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        // 状态查询不依赖登录，避免前端因会话波动误判为“AI获取失败”
        result.put("success", true);
        result.put("data", aiService.aiStatus());
        return result;
    }

    @GetMapping("/client")
    public Map<String, Object> client(@RequestParam Integer productId, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");
        String role = String.valueOf(session.getAttribute("role"));
        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }
        if (!"client".equals(role)) {
            result.put("success", false);
            result.put("message", "仅普通用户可使用导购AI");
            return result;
        }
        Product product = productMapper.findById(productId);
        if (product == null) {
            result.put("success", false);
            result.put("message", "商品不存在");
            return result;
        }

        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("product", product);
        snapshot.put("topProducts", orderItemMapper.top5Products());
        Map<String, Object> advice = aiService.clientAdvice(snapshot);
        result.put("success", true);
        result.put("data", advice);
        return result;
    }

    @GetMapping("/merchant")
    public Map<String, Object> merchant(@RequestParam(defaultValue = "10") Integer threshold, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");
        String role = String.valueOf(session.getAttribute("role"));
        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }
        if (!"merchant".equals(role)) {
            result.put("success", false);
            result.put("message", "仅商家可使用经营AI");
            return result;
        }

        Map<String, Object> snapshot = new HashMap<>();
        snapshot.put("salesTrend", orderMapper.salesTrend());
        snapshot.put("topProducts", orderItemMapper.top5Products());
        snapshot.put("statusRatio", orderMapper.statusRatio());
        snapshot.put("categorySales", orderItemMapper.categorySales());
        snapshot.put("monthlyOrders", orderMapper.monthlyOrders());
        snapshot.put("totalSales", orderMapper.totalSales());
        snapshot.put("totalOrders", orderMapper.totalOrders());
        snapshot.put("paidOrders", orderMapper.countByStatus("paid"));
        snapshot.put("lowStock", productMapper.findLowStock(threshold));

        Map<String, Object> advice = aiService.merchantAdvice(snapshot);
        result.put("success", true);
        result.put("data", advice);
        return result;
    }
}

