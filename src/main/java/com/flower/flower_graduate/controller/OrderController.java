package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.entity.*;
import com.flower.flower_graduate.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Autowired
    private CartMapper cartMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private ProductMapper productMapper;

    // 下单：把购物车中的所有商品生成订单
    @PostMapping("/create")
    @Transactional
    public Map<String, Object> create(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        // 获取购物车列表
        List<Cart> cartList = cartMapper.findByUserId(userId);
        if (cartList == null || cartList.isEmpty()) {
            result.put("success", false);
            result.put("message", "购物车为空");
            return result;
        }

        // 计算总金额，并检查库存
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<Map<String, Object>> orderItems = new ArrayList<>();

        for (Cart cart : cartList) {
            Product product = productMapper.findById(cart.getProductId());
            if (product == null) {
                result.put("success", false);
                result.put("message", "商品不存在: " + cart.getProductId());
                return result;
            }
            if (product.getStock() < cart.getQuantity()) {
                result.put("success", false);
                result.put("message", "库存不足: " + product.getName());
                return result;
            }

            BigDecimal itemTotal = product.getPrice().multiply(new BigDecimal(cart.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);

            Map<String, Object> item = new HashMap<>();
            item.put("product", product);
            item.put("quantity", cart.getQuantity());
            orderItems.add(item);
        }

        // 创建订单
        Order order = new Order();
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setStatus("pending");
        orderMapper.insert(order);

        // 创建订单明细，扣减库存
        for (Map<String, Object> item : orderItems) {
            Product product = (Product) item.get("product");
            Integer quantity = (Integer) item.get("quantity");

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setProductId(product.getId());
            orderItem.setQuantity(quantity);
            orderItem.setPrice(product.getPrice());
            orderItemMapper.insert(orderItem);

            // 扣减库存
            productMapper.reduceStock(product.getId(), quantity);
        }

        // 清空购物车
        cartMapper.deleteByUserId(userId);

        result.put("success", true);
        result.put("message", "下单成功");
        result.put("orderId", order.getId());
        result.put("totalAmount", totalAmount);
        return result;
    }

    // 获取订单列表
    @GetMapping("/list")
    public Map<String, Object> list(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        List<Order> orders = orderMapper.findByUserId(userId);
        List<Map<String, Object>> orderList = new ArrayList<>();

        for (Order order : orders) {
            Map<String, Object> orderInfo = new HashMap<>();
            orderInfo.put("id", order.getId());
            orderInfo.put("totalAmount", order.getTotalAmount());
            orderInfo.put("status", order.getStatus());
            orderInfo.put("createTime", order.getCreateTime());

            // 获取订单明细
            List<OrderItem> items = orderItemMapper.findByOrderId(order.getId());
            List<Map<String, Object>> itemList = new ArrayList<>();
            for (OrderItem item : items) {
                Product product = productMapper.findById(item.getProductId());
                Map<String, Object> itemInfo = new HashMap<>();
                itemInfo.put("productName", product != null ? product.getName() : "未知商品");
                itemInfo.put("quantity", item.getQuantity());
                itemInfo.put("price", item.getPrice());
                itemList.add(itemInfo);
            }
            orderInfo.put("items", itemList);
            orderList.add(orderInfo);
        }

        result.put("success", true);
        result.put("orders", orderList);
        return result;
    }
}