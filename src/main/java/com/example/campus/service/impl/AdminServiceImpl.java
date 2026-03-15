package com.example.campus.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.campus.common.util.JwtUtil;
import com.example.campus.common.util.SecureUtil;
import com.example.campus.entity.Admin;
import com.example.campus.entity.User;
import com.example.campus.mapper.AdminMapper;
import com.example.campus.mapper.UserMapper;
import com.example.campus.service.IAdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class AdminServiceImpl extends ServiceImpl<AdminMapper, Admin> implements IAdminService {

    // 默认头像
    private static final String DEFAULT_AVATAR = "/files/default_avatar.png";

    @Override
    public String login(String username, String password) {
        QueryWrapper<Admin> query = new QueryWrapper<>();
        query.eq("username", username);
        Admin admin = getOne(query);

        if (admin == null){
            throw new RuntimeException("管理员账号不存在");
        }

        if (admin.getIsDisabled() != null && admin.getIsDisabled() == 1) {
            throw new RuntimeException("该账号已被停用");
        }

        if (!admin.getPassword().equals(SecureUtil.md5(password))) {
            throw new RuntimeException("密码错误");
        }

        // Token身份标记为 "admin"
        return JwtUtil.createToken(admin.getId(), admin.getUsername(), "admin");
    }

    @Override
    public void createAdmin(String operatorToken, Admin newAdmin) {
        // 鉴权
        checkSuperAdmin(operatorToken);

        // 查重
        QueryWrapper<Admin> query = new QueryWrapper<>();
        query.eq("username", newAdmin.getUsername());
        if (count(query) > 0) {
            throw new RuntimeException("管理员账号已存在");
        }

        // 设置初始值
        newAdmin.setPassword(SecureUtil.md5(newAdmin.getPassword()));
        newAdmin.setNickname("管理员" + newAdmin.getUsername());
        newAdmin.setAvatar(DEFAULT_AVATAR); // 使用默认头像
        newAdmin.setRole("ADMIN"); // 只能是普通管理员
        newAdmin.setIsDisabled(0); // 默认启用

        // 保存
        save(newAdmin);
    }

    @Override
    public void deleteAdmin(String operatorToken, Long adminId) {
        checkSuperAdmin(operatorToken);
        Admin target = getById(adminId);
        if (target != null && "SUPER".equals(target.getRole())) {
            throw new RuntimeException("无法删除超级管理员");
        }
        removeById(adminId);
    }

    @Override
    public void updateAdminStatus(String operatorToken, Long adminId, Integer status) {
        checkSuperAdmin(operatorToken);
        Admin target = getById(adminId);
        if (target != null && "SUPER".equals(target.getRole())) {
            throw new RuntimeException("无法停用超级管理员");
        }
        if (target != null) {
            target.setIsDisabled(status);
            updateById(target);
        }
    }

    @Override
    public List<Admin> getAllAdmins(String operatorToken) {
        // 鉴权
        checkSuperAdmin(operatorToken);

        // 查询所有管理员
        List<Admin> list = list();

        // 清除密码
        for (Admin admin : list) {
            admin.setPassword(null);
        }
        return list;
    }

    @Override
    public Admin getAdminInfo(String token) {
        String username = JwtUtil.getUsername(token);
        String userType = JwtUtil.getUserType(token);

        if (username == null || !"admin".equals(userType)) {
            throw new RuntimeException("身份校验失败");
        }

        QueryWrapper<Admin> query = new QueryWrapper<>();
        query.eq("username", username);
        Admin admin = getOne(query);
        if (admin == null) {
            throw new RuntimeException("账号不存在");
        }

        admin.setPassword(null);
        return admin;
    }

    // 鉴权方法
    private void checkSuperAdmin(String token) {
        String username = JwtUtil.getUsername(token);
        String type = JwtUtil.getUserType(token);

        if (username == null || !"admin".equals(type)) {
            throw new RuntimeException("无权操作");
        }

        QueryWrapper<Admin> query = new QueryWrapper<>();
        query.eq("username", username);
        Admin admin = getOne(query);

        if (admin == null || !"SUPER".equals(admin.getRole())) {
            throw new RuntimeException("权限不足：仅超级管理员可操作");
        }
    }


    @Autowired
    private UserMapper userMapper;

    // 获取普通用户列表
    @Override
    public List<User> getAllUsers(String operatorToken, String queryName) {
        checkSuperAdmin(operatorToken);

        QueryWrapper<User> query = new QueryWrapper<>();
        // 如果传了 queryName，就进行模糊查询
        if (StringUtils.hasText(queryName)) {
            query.like("username", queryName).or().like("nickname", queryName);
        }
        // 按注册时间倒序排
        query.orderByDesc("create_time");

        List<User> list = userMapper.selectList(query);

        // 脱敏
        for (User u : list) {
            u.setPassword(null);
        }
        return list;
    }

    // 停用/启用 普通用户
    @Override
    public void updateUserStatus(String operatorToken, Long userId, Integer status) {
        checkSuperAdmin(operatorToken);

        User user = userMapper.selectById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        user.setIsDisabled(status);
        userMapper.updateById(user);
    }

    // 删除普通用户
    @Override
    public void deleteUser(String operatorToken, Long userId) {
        checkSuperAdmin(operatorToken);

        // 做物理删除
        // 先只删数据库记录
        userMapper.deleteById(userId);
    }
}