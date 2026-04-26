package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.entity.Product;
import com.flower.flower_graduate.mapper.ProductMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import javax.servlet.http.HttpSession;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @Autowired
    private ProductMapper productMapper;

    @GetMapping
    public List<Product> getProducts(@RequestParam(required = false) String category) {
        if (category == null || category.trim().isEmpty()) {
            return productMapper.findAll();
        }
        return productMapper.findByCategory(category.trim());
    }

    @GetMapping("/{id:\\d+}")
    public Map<String, Object> detail(@PathVariable Integer id) {
        Map<String, Object> result = new HashMap<>();
        Product product = productMapper.findById(id);
        if (product == null) {
            result.put("success", false);
            result.put("message", "商品不存在");
            return result;
        }
        result.put("success", true);
        result.put("data", product);
        return result;
    }

    @GetMapping("/low-stock")
    public List<Product> lowStock(@RequestParam(defaultValue = "10") Integer threshold) {
        return productMapper.findLowStock(threshold);
    }

    @GetMapping("/page")
    public Map<String, Object> page(@RequestParam(defaultValue = "1") Integer page,
                                    @RequestParam(defaultValue = "6") Integer size,
                                    @RequestParam(required = false) String category) {
        Map<String, Object> result = new HashMap<>();
        int validPage = page == null || page < 1 ? 1 : page;
        int validSize = size == null || size < 1 ? 6 : size;
        String validCategory = category == null ? null : category.trim();

        long total = productMapper.countByCategory(validCategory);
        int offset = (validPage - 1) * validSize;
        List<Product> records = productMapper.pageByCategory(validCategory, offset, validSize);
        long totalPages = (total + validSize - 1) / validSize;

        result.put("records", records);
        result.put("total", total);
        result.put("page", validPage);
        result.put("size", validSize);
        result.put("totalPages", totalPages);
        return result;
    }

    @PostMapping("/add")
    public Map<String, Object> add(@RequestBody Product product, HttpSession session) {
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
            result.put("message", "仅商家可管理商品");
            return result;
        }
        productMapper.insert(product);
        result.put("success", true);
        result.put("message", "新增成功");
        return result;
    }

    @PostMapping("/update")
    public Map<String, Object> update(@RequestBody Product product, HttpSession session) {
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
            result.put("message", "仅商家可管理商品");
            return result;
        }
        int affected = productMapper.update(product);
        result.put("success", affected > 0);
        result.put("message", affected > 0 ? "修改成功" : "修改失败");
        return result;
    }

    @DeleteMapping("/delete/{id}")
    public Map<String, Object> delete(@PathVariable Integer id, HttpSession session) {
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
            result.put("message", "仅商家可管理商品");
            return result;
        }
        int affected = productMapper.deleteById(id);
        result.put("success", affected > 0);
        result.put("message", affected > 0 ? "删除成功" : "删除失败");
        return result;
    }
}