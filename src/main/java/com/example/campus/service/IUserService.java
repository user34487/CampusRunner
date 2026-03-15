package com.example.campus.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.campus.entity.User;

public interface IUserService extends IService<User> {

    // 登录
    String login(String username, String password);

    // 注册
    String register(User user);

    // 获取个人信息
    User getUserInfo(String token);

    // 修改个人信息
    User updateUserInfo(String token, User user);

    // 获取用户公开名片
    User getUserPublicCard(String token,Long targetUserId);
}