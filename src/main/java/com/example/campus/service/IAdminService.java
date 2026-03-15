package com.example.campus.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.campus.entity.Admin;
import com.example.campus.entity.User;

import java.util.List;

public interface IAdminService extends IService<Admin> {

    String login(String username, String password);

    // 创建普通管理员
    void createAdmin(String operatorToken, Admin newAdmin);

    // 删除管理员
    void deleteAdmin(String operatorToken, Long adminId);

    // 停用/启用管理员
    void updateAdminStatus(String operatorToken, Long adminId, Integer status);

    // 获取所有管理员列表
    List<Admin> getAllAdmins(String operatorToken);

    Admin getAdminInfo(String token);

    // 参数 queryName: 可选，用于按用户名模糊搜索 (比如搜 "zhang")
    List<User> getAllUsers(String operatorToken, String queryName);

    // 停用/启用 普通用户
    void updateUserStatus(String operatorToken, Long userId, Integer status);

    // 删除普通用户
    void deleteUser(String operatorToken, Long userId);
}