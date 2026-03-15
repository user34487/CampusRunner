package com.example.campus.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.campus.common.util.JwtUtil;
import com.example.campus.common.util.SecureUtil;
import com.example.campus.entity.User;
import com.example.campus.mapper.UserMapper;
import com.example.campus.service.IUserService;
import org.springframework.stereotype.Service;

import java.io.File;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    // 文件存储策略
    private static final String BASE_PATH = "D:/CampusStorage/";
    private static final String DEFAULT_AVATAR = "/files/default_avatar.png";
    // 需要创建的子文件夹列表
    private static final String[] MODULE_FOLDERS = {
            "avatar", // 头像
            "task",   // 跑腿/求助图片
            "forum",  // 论坛图片
            "chat",   // 私聊文件
            "proof"   // 完工证明
    };

    @Override
    public String login(String username, String password) {
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", username);
        User user = getOne(query);

        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        if (user.getIsDisabled() != null && user.getIsDisabled() == 1) {
            throw new RuntimeException("账号已被停用，请联系管理员");
        }

        String encryptPassword = SecureUtil.md5(password);
        if (!user.getPassword().equals(encryptPassword)) {
            throw new RuntimeException("密码错误");
        }

        return JwtUtil.createToken(user.getId(), user.getUsername(), "user");
    }

    @Override
    public String register(User user) {
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", user.getUsername());
        if (count(query) > 0) {
            throw new RuntimeException("该账号已存在");
        }

        // 设置初始值
        user.setPassword(SecureUtil.md5(user.getPassword())); // 加密
        user.setRole("USER"); // 设置为普通用户
        user.setCoins(5000); // 初始金币
        user.setAvatar(DEFAULT_AVATAR); // 默认头像
        user.setNickname(user.getUsername()); // 昵称默认用户名

        // 创建用户目录
        createUserDirectoryStructure(user.getUsername());

        // 保存到数据库
        if (!save(user)) {
            throw new RuntimeException("注册失败");
        }

        // 返回 Token
        return JwtUtil.createToken(user.getId(), user.getUsername(), "user");
    }

    @Override
    public User getUserInfo(String token) {
        // 解析 Token
        String username = JwtUtil.getUsername(token);
        String userType = JwtUtil.getUserType(token);

        // 确保Token有效且身份是 user
        if (username == null || !"user".equals(userType)) {
            throw new RuntimeException("无效的Token或身份不匹配");
        }

        // 查询
        QueryWrapper<User> query = new QueryWrapper<>();
        query.eq("username", username);
        User user = getOne(query);

        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 清除密码
        user.setPassword(null);
        return user;
    }

    @Override
    public User getUserPublicCard(String token, Long userId) {
        // 1. 鉴权：解析 Token 确保有效
        String viewerName = JwtUtil.getUsername(token);
        if (viewerName == null) {
            throw new RuntimeException("请先登录");
        }

        // 2. 查询目标用户 (通过 ID)
        User user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 3. 脱敏处理 (只保留公开信息)
        User card = new User();
        card.setId(user.getId());
        // card.setUsername(user.getUsername()); // 账号通常不公开，如果你想公开可以放开
        card.setNickname(user.getNickname());
        card.setAvatar(user.getAvatar());
        card.setCreateTime(user.getCreateTime());

        // 显式隐藏敏感字段
        card.setPassword(null);
        card.setCoins(null);
        card.setRole(null);
        // card.setToken(null);
        card.setIsDisabled(null);
        card.setUsername(null);

        return card;
    }

    @Override
    public User updateUserInfo(String token, User user) {
        // === 占位函数，后续实现 ===
        // 思路：解析token -> 查用户 -> updateById -> 返回新数据
        return null;
    }

    /**
     * 初始化用户目录结构
     */
    private void createUserDirectoryStructure(String username) {
        String userRootPath = BASE_PATH + username + "/";

        // 创建用户根目录 D:/CampusStorage/{username}/
        File userRoot = new File(userRootPath);
        if (!userRoot.exists()) {
            userRoot.mkdirs();
        }

        // 创建子文件夹
        for (String module : MODULE_FOLDERS) {
            File moduleDir = new File(userRootPath + module);
            if (!moduleDir.exists()) {
                moduleDir.mkdirs();
            }
        }
    }
}