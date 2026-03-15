package com.example.campus.controller;

import com.example.campus.common.Result;
import com.example.campus.entity.Admin;
import com.example.campus.entity.User;
import com.example.campus.service.IAdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private IAdminService adminService;

    // 管理员登录
    @PostMapping("/login")
    public Result<String> login(@RequestBody Admin admin) {
        try {
            String token = adminService.login(admin.getUsername(), admin.getPassword());
            return Result.success(token);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 获取当前登录管理员的信息
    @GetMapping("/info")
    public Result<Admin> getInfo(@RequestHeader("token") String token) {
        try {
            Admin admin = adminService.getAdminInfo(token);
            return Result.success(admin);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 获取所有管理员列表
    @GetMapping("/list")
    public Result<List<Admin>> getList(@RequestHeader("token") String token) {
        try {
            List<Admin> list = adminService.getAllAdmins(token);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 创建普通管理员
    @PostMapping("/create")
    public Result<?> create(@RequestHeader("token") String token, @RequestBody Admin admin) {
        try {
            adminService.createAdmin(token, admin);
            return Result.success("创建成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 停用/启用管理员
    // status: 1-停用, 0-启用
    @PostMapping("/status/{id}/{status}")
    public Result<?> updateStatus(
            @RequestHeader("token") String token,
            @PathVariable Long id,
            @PathVariable Integer status) {
        try {
            adminService.updateAdminStatus(token, id, status);
            return Result.success("状态更新成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 删除管理员
    @DeleteMapping("/delete/{id}")
    public Result<?> delete(@RequestHeader("token") String token, @PathVariable Long id) {
        try {
            adminService.deleteAdmin(token, id);
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 1. 获取用户列表 (支持搜索)
    // GET /admin/users?name=zhang
    @GetMapping("/users")
    public Result<List<User>> getUserList(
            @RequestHeader("token") String token,
            @RequestParam(value = "name", required = false) String name) {
        try {
            List<User> list = adminService.getAllUsers(token, name);
            return Result.success(list);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 2. 停用/启用 用户
    // POST /admin/user/status/{id}/{status}
    @PostMapping("/user/status/{id}/{status}")
    public Result<?> updateUserStatus(
            @RequestHeader("token") String token,
            @PathVariable Long id,
            @PathVariable Integer status) {
        try {
            adminService.updateUserStatus(token, id, status);
            return Result.success("操作成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 3. 删除 用户
    @DeleteMapping("/user/delete/{id}")
    public Result<?> deleteUser(
            @RequestHeader("token") String token,
            @PathVariable Long id) {
        try {
            adminService.deleteUser(token, id);
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}