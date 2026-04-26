package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.entity.*;
import com.flower.flower_graduate.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;

@RestController
@RequestMapping("/api/order")
public class OrderController {
    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_PAID = "paid";
    private static final String STATUS_SHIPPED = "shipped";
    private static final String STATUS_COMPLETED = "completed";
    private static final String STATUS_REJECTED = "rejected";

    @Autowired
    private CartMapper cartMapper;

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderItemMapper orderItemMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // 下单：把购物车中的所有商品生成订单
    @PostMapping("/create")
    @Transactional
    public Map<String, Object> create(HttpSession session) {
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
            result.put("message", "仅普通用户可下单");
            return result;
        }

        // 获取购物车列表
        List<Cart> cartList = cartMapper.findByUserId(userId);
        if (cartList == null || cartList.isEmpty()) {
            result.put("success", false);
            result.put("message", "购物车为空");
            return result;
        }

        // 计算总金额，创建待支付订单（库存在支付时再扣减，避免提前占用）
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<Map<String, Object>> orderItems = new ArrayList<>();

        for (Cart cart : cartList) {
            Product product = productMapper.findById(cart.getProductId());
            if (product == null) {
                result.put("success", false);
                result.put("message", "商品不存在: " + cart.getProductId());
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
        order.setStatus(STATUS_PENDING);
        orderMapper.insert(order);

        // 创建订单明细（不在此阶段扣库存）
        for (Map<String, Object> item : orderItems) {
            Product product = (Product) item.get("product");
            Integer quantity = (Integer) item.get("quantity");

            OrderItem orderItem = new OrderItem();
            orderItem.setOrderId(order.getId());
            orderItem.setProductId(product.getId());
            orderItem.setQuantity(quantity);
            orderItem.setPrice(product.getPrice());
            orderItemMapper.insert(orderItem);
        }

        // 清空购物车
        cartMapper.deleteByUserId(userId);

        result.put("success", true);
        result.put("message", "下单成功");
        result.put("orderId", order.getId());
        result.put("totalAmount", totalAmount);
        result.put("statusZh", toStatusZh(STATUS_PENDING));
        return result;
    }

    // 立即购买：直接从商品创建待支付订单
    @PostMapping("/buyNow")
    @Transactional
    public Map<String, Object> buyNow(@RequestParam Integer productId,
                                      @RequestParam(defaultValue = "1") Integer quantity,
                                      HttpSession session) {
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
            result.put("message", "仅普通用户可下单");
            return result;
        }
        if (quantity == null || quantity <= 0) {
            result.put("success", false);
            result.put("message", "购买数量必须大于0");
            return result;
        }

        Product product = productMapper.findById(productId);
        if (product == null) {
            result.put("success", false);
            result.put("message", "商品不存在");
            return result;
        }
        if (product.getStock() < quantity) {
            result.put("success", false);
            result.put("message", "库存不足");
            return result;
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setStatus(STATUS_PENDING);
        order.setTotalAmount(product.getPrice().multiply(new BigDecimal(quantity)));
        orderMapper.insert(order);

        OrderItem orderItem = new OrderItem();
        orderItem.setOrderId(order.getId());
        orderItem.setProductId(productId);
        orderItem.setQuantity(quantity);
        orderItem.setPrice(product.getPrice());
        orderItemMapper.insert(orderItem);

        result.put("success", true);
        result.put("message", "下单成功，待支付");
        result.put("orderId", order.getId());
        return result;
    }

    // 获取订单列表
    @GetMapping("/list")
    public Map<String, Object> list(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");
        String role = String.valueOf(session.getAttribute("role"));

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }
        if ("merchant".equals(role)) {
            result.put("success", false);
            result.put("message", "商家请使用查看所有订单接口");
            return result;
        }

        List<Order> orders = orderMapper.findByUserId(userId);
        List<Map<String, Object>> orderList = new ArrayList<>();

        for (Order order : orders) {
            Map<String, Object> orderInfo = new HashMap<>();
            orderInfo.put("id", order.getId());
            orderInfo.put("totalAmount", order.getTotalAmount());
            orderInfo.put("status", order.getStatus());
            orderInfo.put("statusZh", toStatusZh(order.getStatus()));
            orderInfo.put("deliveryAddress", order.getDeliveryAddress());
            orderInfo.put("receiverName", order.getReceiverName());
            orderInfo.put("receiverPhone", order.getReceiverPhone());
            orderInfo.put("deliveryTime", order.getDeliveryTime());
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

    @GetMapping("/all")
    public Map<String, Object> all(HttpSession session) {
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
            result.put("message", "仅商家可查看所有订单");
            return result;
        }
        List<Order> orders = orderMapper.findAll();
        List<Map<String, Object>> orderList = new ArrayList<>();
        for (Order order : orders) {
            Map<String, Object> orderInfo = new HashMap<>();
            orderInfo.put("id", order.getId());
            orderInfo.put("userId", order.getUserId());
            orderInfo.put("totalAmount", order.getTotalAmount());
            orderInfo.put("status", order.getStatus());
            orderInfo.put("statusZh", toStatusZh(order.getStatus()));
            orderInfo.put("receiverName", order.getReceiverName());
            orderInfo.put("receiverPhone", order.getReceiverPhone());
            orderInfo.put("deliveryAddress", order.getDeliveryAddress());
            orderInfo.put("deliveryTime", order.getDeliveryTime());
            orderInfo.put("createTime", order.getCreateTime());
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

    @PostMapping("/saveDelivery")
    public Map<String, Object> saveDelivery(@RequestParam Integer orderId,
                                            @RequestParam String deliveryAddress,
                                            @RequestParam String receiverName,
                                            @RequestParam String receiverPhone,
                                            @RequestParam String deliveryTime,
                                            HttpSession session) {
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
            result.put("message", "仅普通用户可填写收货信息");
            return result;
        }
        if (deliveryAddress == null || deliveryAddress.trim().isEmpty()
                || receiverName == null || receiverName.trim().isEmpty()
                || receiverPhone == null || receiverPhone.trim().isEmpty()
                || deliveryTime == null || deliveryTime.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "收货信息不能为空");
            return result;
        }
        if (!receiverPhone.matches("^1\\d{10}$")) {
            result.put("success", false);
            result.put("message", "手机号格式不正确");
            return result;
        }

        Order order = orderMapper.findByIdAndUserId(orderId, userId);
        if (order == null) {
            result.put("success", false);
            result.put("message", "订单不存在或无权限");
            return result;
        }
        if (STATUS_SHIPPED.equals(order.getStatus()) || STATUS_COMPLETED.equals(order.getStatus()) || STATUS_REJECTED.equals(order.getStatus())) {
            result.put("success", false);
            result.put("message", "当前订单状态不允许修改收货信息");
            return result;
        }

        LocalDateTime dt;
        try {
            dt = LocalDateTime.parse(deliveryTime);
        } catch (DateTimeParseException e) {
            result.put("success", false);
            result.put("message", "配送时间格式错误");
            return result;
        }

        int affected = orderMapper.updateDeliveryInfo(orderId, userId, deliveryAddress.trim(),
                receiverName.trim(), receiverPhone.trim(), dt);
        result.put("success", affected > 0);
        result.put("message", affected > 0 ? "收货信息保存成功" : "保存失败，订单不存在或无权限");
        return result;
    }

    @PostMapping("/updateStatus")
    public Map<String, Object> updateStatus(@RequestParam Integer orderId,
                                            @RequestParam String status,
                                            HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        String role = String.valueOf(session.getAttribute("role"));
        if (!"merchant".equals(role)) {
            result.put("success", false);
            result.put("message", "仅商家可手动更新状态");
            return result;
        }

        Set<String> allowed = new HashSet<>(Arrays.asList(STATUS_PENDING, STATUS_PAID, STATUS_SHIPPED, STATUS_COMPLETED, STATUS_REJECTED));
        if (status == null || !allowed.contains(status)) {
            result.put("success", false);
            result.put("message", "状态不合法");
            return result;
        }

        Order order = orderMapper.findByIdAndUserId(orderId, userId);
        if (order == null) {
            result.put("success", false);
            result.put("message", "订单不存在或无权限");
            return result;
        }

        // 待支付 -> 已支付 时才扣库存
        if (STATUS_PENDING.equals(order.getStatus()) && STATUS_PAID.equals(status)) {
            try {
                TransactionTemplate tx = new TransactionTemplate(transactionManager);
                tx.executeWithoutResult(s -> payOrderWithStockCheck(orderId, userId));
                result.put("success", true);
                result.put("message", "支付成功，订单已更新为已支付");
                return result;
            } catch (RuntimeException e) {
                result.put("success", false);
                result.put("message", "支付失败：" + e.getMessage());
                return result;
            }
        }

        if (STATUS_REJECTED.equals(order.getStatus()) || STATUS_COMPLETED.equals(order.getStatus())) {
            result.put("success", false);
            result.put("message", "该订单状态不可再变更");
            return result;
        }

        int affected = orderMapper.updateStatus(orderId, userId, status);
        result.put("success", affected > 0);
        result.put("message", affected > 0 ? "订单状态更新成功" : "订单状态更新失败");
        return result;
    }

    @PostMapping("/pay")
    public Map<String, Object> pay(@RequestParam Integer orderId, HttpSession session) {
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
            result.put("message", "仅普通用户可支付");
            return result;
        }
        Order order = orderMapper.findByIdAndUserId(orderId, userId);
        if (order == null) {
            result.put("success", false);
            result.put("message", "订单不存在或无权限");
            return result;
        }
        if (!STATUS_PENDING.equals(order.getStatus())) {
            result.put("success", false);
            result.put("message", "仅待支付订单可支付");
            return result;
        }
        try {
            TransactionTemplate tx = new TransactionTemplate(transactionManager);
            tx.executeWithoutResult(s -> payOrderWithStockCheck(orderId, userId));
            result.put("success", true);
            result.put("message", "支付成功");
        } catch (RuntimeException e) {
            result.put("success", false);
            result.put("message", "支付失败：" + e.getMessage());
        }
        return result;
    }

    protected void payOrderWithStockCheck(Integer orderId, Integer userId) {
        Order latest = orderMapper.findByIdAndUserId(orderId, userId);
        if (latest == null || !STATUS_PENDING.equals(latest.getStatus())) {
            throw new RuntimeException("订单状态已变化，请刷新后重试");
        }
        List<OrderItem> items = orderItemMapper.findByOrderId(orderId);
        if (items == null || items.isEmpty()) {
            throw new RuntimeException("订单明细为空");
        }

        for (OrderItem item : items) {
            Product product = productMapper.findById(item.getProductId());
            if (product == null) {
                throw new RuntimeException("商品不存在");
            }
            int affected = productMapper.reduceStock(item.getProductId(), item.getQuantity());
            if (affected == 0) {
                throw new RuntimeException("库存不足: " + product.getName());
            }
        }
        orderMapper.updateStatus(orderId, userId, STATUS_PAID);
    }

    private String toStatusZh(String status) {
        if (STATUS_PENDING.equals(status)) return "待支付";
        if (STATUS_PAID.equals(status)) return "已支付";
        if (STATUS_SHIPPED.equals(status)) return "已发货";
        if (STATUS_COMPLETED.equals(status)) return "已完成";
        if (STATUS_REJECTED.equals(status)) return "已驳回";
        return "未知状态";
    }
}