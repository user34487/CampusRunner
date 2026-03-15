package com.example.campus.service;

import org.springframework.web.multipart.MultipartFile;

public interface IFileService {
    /**
     * 文件上传业务逻辑
     * @param file 前端传来的文件
     * @param module 模块名称
     * @param token 用户 Token
     * @return 文件的访问 URL
     */
    String upload(MultipartFile file, String module, String token);
}