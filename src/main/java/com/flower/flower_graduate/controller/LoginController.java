package com.flower.flower_graduate.controller;

import com.flower.flower_graduate.entity.User;
import com.flower.flower_graduate.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class LoginController {

    @Autowired
    private UserMapper userMapper;

    @PostMapping("/register")
    public Map<String, Object> register(@RequestParam String username,
                                        @RequestParam String password) {
        Map<String, Object> result = new HashMap<>();
        if (username == null || username.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "用户名和密码不能为空");
            return result;
        }

        User exists = userMapper.findByUsername(username.trim());
        if (exists != null) {
            result.put("success", false);
            result.put("message", "用户名已存在");
            return result;
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setPassword(password.trim());
        user.setRole("client");
        userMapper.insert(user);
        result.put("success", true);
        result.put("message", "注册成功");
        return result;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestParam String username,
                                     @RequestParam String password,
                                     HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        User user = userMapper.login(username, password);

        if (user != null) {
            String role = (user.getRole() == null || user.getRole().trim().isEmpty()) ? "client" : user.getRole();
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            session.setAttribute("role", role);
            result.put("success", true);
            result.put("message", "登录成功");
            result.put("userId", user.getId());
            result.put("username", user.getUsername());
            result.put("role", role);
        } else {
            result.put("success", false);
            result.put("message", "用户名或密码错误");
        }
        return result;
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        session.invalidate();
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "已退出");
        return result;
    }

    @GetMapping("/currentUser")
    public Map<String, Object> currentUser(HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");
        if (userId != null) {
            result.put("loggedIn", true);
            result.put("userId", userId);
            result.put("username", session.getAttribute("username"));
            result.put("role", session.getAttribute("role"));
        } else {
            result.put("loggedIn", false);
        }
        return result;
    }
}