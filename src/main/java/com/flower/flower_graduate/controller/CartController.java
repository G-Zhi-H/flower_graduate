package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.entity.Cart;
import com.flower.flower_graduate.entity.Product;
import com.flower.flower_graduate.mapper.CartMapper;
import com.flower.flower_graduate.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.*;

@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Autowired
    private CartMapper cartMapper;

    @Autowired
    private ProductMapper productMapper;

    // 添加到购物车
    @PostMapping("/add")
    public Map<String, Object> add(@RequestParam Integer productId,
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
            result.put("message", "仅普通用户可使用购物车");
            return result;
        }

        Product product = productMapper.findById(productId);
        if (product == null) {
            result.put("success", false);
            result.put("message", "商品不存在");
            return result;
        }
        if (quantity == null || quantity <= 0) {
            result.put("success", false);
            result.put("message", "数量必须大于0");
            return result;
        }

        Cart cart = new Cart();
        Cart exists = cartMapper.findByUserIdAndProductId(userId, productId);
        int currentQuantity = exists == null ? 0 : exists.getQuantity();
        if (currentQuantity + quantity > product.getStock()) {
            result.put("success", false);
            result.put("message", "添加失败，库存不足");
            return result;
        }
        if (exists != null) {
            cartMapper.increaseQuantity(exists.getId(), quantity);
        } else {
            cart.setUserId(userId);
            cart.setProductId(productId);
            cart.setQuantity(quantity);
            cartMapper.insert(cart);
        }

        result.put("success", true);
        result.put("message", "添加成功");
        return result;
    }

    // 查看购物车列表（带商品详情）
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
        if (!"client".equals(role)) {
            result.put("success", false);
            result.put("message", "仅普通用户可使用购物车");
            return result;
        }

        List<Cart> cartList = cartMapper.findByUserId(userId);
        List<Map<String, Object>> items = new ArrayList<>();

        for (Cart cart : cartList) {
            Product product = productMapper.findById(cart.getProductId());
            if (product != null) {
                Map<String, Object> item = new HashMap<>();
                item.put("cartId", cart.getId());
                item.put("productId", product.getId());
                item.put("productName", product.getName());
                item.put("price", product.getPrice());
                item.put("quantity", cart.getQuantity());
                item.put("total", product.getPrice().multiply(new java.math.BigDecimal(cart.getQuantity())));
                items.add(item);
            }
        }

        result.put("success", true);
        result.put("items", items);
        return result;
    }

    // 删除购物车项
    @DeleteMapping("/delete/{cartId}")
    public Map<String, Object> delete(@PathVariable Integer cartId, HttpSession session) {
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
            result.put("message", "仅普通用户可使用购物车");
            return result;
        }

        cartMapper.deleteById(cartId);
        result.put("success", true);
        result.put("message", "删除成功");
        return result;
    }
}