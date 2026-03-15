package com.example.campus.service.impl;

import com.example.campus.common.util.JwtUtil;
import com.example.campus.service.IFileService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class FileServiceImpl implements IFileService {

    // 基础存储路径
    private static final String BASE_PATH = "D:/CampusStorage/";

    // 允许的模块列表
    private static final List<String> ALLOWED_MODULES = Arrays.asList("avatar", "task", "forum", "chat", "proof");

    @Override
    public String upload(MultipartFile file, String module, String token) {
        // 1. 校验 Token 和 身份
        String username = JwtUtil.getUsername(token);
        String userType = JwtUtil.getUserType(token);

        if (username == null) {
            throw new RuntimeException("Token无效，请重新登录");
        }

        // 目前限制只有普通用户(student)能上传
        if (!"user".equals(userType)) {
            throw new RuntimeException("上传失败：当前身份无上传权限");
        }

        // 2. 基础校验
        if (file.isEmpty()) {
            throw new RuntimeException("文件不能为空");
        }

        // 3. 校验模块名称
        if (!ALLOWED_MODULES.contains(module)) {
            throw new RuntimeException("无效的模块名称: " + module);
        }

        // 4. 构造存储目录: D:/CampusStorage/{username}/{module}/
        String dirPath = BASE_PATH + username + "/" + module + "/";
        File dir = new File(dirPath);

        // 自动补全目录（防止目录被误删）
        if (!dir.exists()) {
            dir.mkdirs();
        }

        // 5. 生成规范的新文件名
        // 格式：MODULE_yyyyMMddHHmmss_UUID前8位.后缀
        String originalFilename = file.getOriginalFilename();
        String suffix = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            suffix = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmss");
        String timeStr = sdf.format(new Date());
        String uuidStr = UUID.randomUUID().toString().replaceAll("-", "").substring(0, 8);

        String newFileName = module.toUpperCase() + "_" + timeStr + "_" + uuidStr + suffix;

        // 6. 执行保存
        File dest = new File(dir, newFileName);
        try {
            file.transferTo(dest);
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("文件写入硬盘失败: " + e.getMessage());
        }

        // 7. 返回 URL
        return "/files/" + username + "/" + module + "/" + newFileName;
    }
}