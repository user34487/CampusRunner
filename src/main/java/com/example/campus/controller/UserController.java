package com.example.campus.controller;

import com.example.campus.common.Result;
import com.example.campus.entity.User;
import com.example.campus.service.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private IUserService userService;

    // 注册
    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        try {
            String token = userService.register(user);
            return Result.success(token);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 登录
    @PostMapping("/login")
    public Result<String> login(@RequestBody User user) {
        try {
            String token = userService.login(user.getUsername(), user.getPassword());
            return Result.success(token);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 获取用户信息
    @GetMapping("/info")
    public Result<User> getUserInfo(@RequestHeader("token") String token) {
        try {
            User user = userService.getUserInfo(token);
            return Result.success(user);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 修改用户信息
    @PostMapping("/update")
    public Result<User> update(@RequestHeader("token") String token, @RequestBody User user) {
        try {
            User updatedUser = userService.updateUserInfo(token, user);
            return Result.success(updatedUser);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 获取用户公开名片
    @GetMapping("/card/{id}")
    public Result<User> getUserCard(
            @RequestHeader("token") String token, // 加上 token 校验
            @PathVariable Long id) {
        try {
            User card = userService.getUserPublicCard(token,id);
            return Result.success(card);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}